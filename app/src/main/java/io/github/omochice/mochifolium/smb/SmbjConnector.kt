package io.github.omochice.mochifolium.smb

import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.mserref.NtStatus
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.mssmb2.SMBApiException
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.common.SMBRuntimeException
import com.hierynomus.smbj.connection.Connection
import com.hierynomus.smbj.session.Session
import com.hierynomus.smbj.share.DiskShare
import com.hierynomus.smbj.share.File as RemoteFile
import com.rapid7.client.dcerpc.mssrvs.ServerService
import com.rapid7.client.dcerpc.transport.SMBTransportFactories
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.util.EnumSet
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext

/** Connects through the smbj library. */
class SmbjConnector(private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO) : SmbConnector {
    private val config =
        SmbConfig.builder()
            .withSecurityProvider(PlatformFirstSecurity())
            // smbj checks the signatures of what it receives only when signing is required.
            // Without this, a book altered on its way would be accepted.
            .withSigningRequired(true)
            .withTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            // By default smbj waits forever for a server that went away.
            .withSoTimeout(TIMEOUT_SECONDS + 1, TimeUnit.SECONDS)
            .build()

    override suspend fun <T> connect(login: SmbLogin, block: suspend (SmbSession) -> T): T =
        withContext(ioDispatcher) {
            try {
                SMBClient(config).use { client ->
                    val (host, port) = hostAndPort(login.address)
                    client.connect(host, port).use { connection ->
                        block(SmbjSession(logIn(connection, login), ioDispatcher))
                    }
                }
            } catch (e: SMBRuntimeException) {
                // A cancelled request surfaces as a failed one.
                currentCoroutineContext().ensureActive()
                throw IOException("Request failed", e)
            }
        }

    private fun logIn(connection: Connection, login: SmbLogin): Session =
        try {
            connection.authenticate(
                AuthenticationContext(login.user, login.password.toCharArray(), "")
            )
        } catch (e: SMBApiException) {
            throw if (e.status in REFUSED_LOGIN) SmbLoginException(e) else e
        }

    private companion object {
        const val TIMEOUT_SECONDS = 30L
        val REFUSED_LOGIN =
            setOf(
                NtStatus.STATUS_ACCESS_DENIED,
                NtStatus.STATUS_LOGON_FAILURE,
                NtStatus.STATUS_PASSWORD_EXPIRED,
                NtStatus.STATUS_ACCOUNT_DISABLED,
                NtStatus.STATUS_LOGON_TYPE_NOT_GRANTED,
            )
    }
}

/**
 * Splits an address into the host and the port, which is the standard one unless given.
 *
 * @throws IOException when the port is not a number.
 */
internal fun hostAndPort(address: String): Pair<String, Int> {
    // More than one colon means an IPv6 address, which has no room for a port without brackets.
    if (address.count { it == ':' } != 1) return address to SMBClient.DEFAULT_PORT
    val port = address.substringAfter(':').toIntOrNull() ?: throw IOException("Not a port")
    return address.substringBefore(':') to port
}

private class SmbjSession(
    private val session: Session,
    private val ioDispatcher: CoroutineDispatcher,
) : SmbSession {
    override suspend fun shares(): List<String> = request {
        try {
            ServerService(SMBTransportFactories.SRVSVC.getTransport(session))
                .shares1
                .filter { it.type == DISK_SHARE && !it.netName.endsWith(HIDDEN_SHARE_SUFFIX) }
                .map { it.netName }
        } catch (e: NoClassDefFoundError) {
            // The library reports a malformed reply with a class that Android does not have.
            throw IOException("Malformed list of shares", e)
        }
    }

    override suspend fun list(folder: SmbPath): List<SmbEntry> = request {
        diskShare(folder)
            .list(folder.remotePath)
            .filter { it.fileName != "." && it.fileName != ".." }
            .map {
                SmbEntry(
                    name = it.fileName,
                    isFolder =
                        it.fileAttributes and FileAttributes.FILE_ATTRIBUTE_DIRECTORY.value != 0L,
                    size = it.endOfFile,
                    modifiedAt = it.lastWriteTime.toEpochMillis(),
                )
            }
    }

    override suspend fun download(file: SmbPath, into: File, onProgress: (Float) -> Unit) {
        val remote = request { open(file) }
        remote.use {
            RandomAccessFile(into, "rw").use { local -> copy(remote, local.channel, onProgress) }
        }
    }

    private fun open(file: SmbPath): RemoteFile =
        diskShare(file)
            .openFile(
                file.remotePath,
                EnumSet.of(AccessMask.GENERIC_READ),
                null,
                EnumSet.of(SMB2ShareAccess.FILE_SHARE_READ),
                SMB2CreateDisposition.FILE_OPEN,
                null,
            )

    // One read at a time leaves the connection idle while each answer travels.
    private suspend fun copy(from: RemoteFile, into: FileChannel, onProgress: (Float) -> Unit) {
        val size = request { from.fileInformation.standardInformation.endOfFile }
        val next = AtomicLong(0)
        val copied = AtomicLong(0)
        coroutineScope {
            repeat(PARALLEL_READS) {
                launch {
                    val buffer = ByteArray(CHUNK_BYTES)
                    var start = next.getAndAdd(CHUNK_BYTES.toLong())
                    while (start < size) {
                        val length = minOf(CHUNK_BYTES.toLong(), size - start).toInt()
                        request { copyChunk(from, into, buffer, start, length) }
                        onProgress(copied.addAndGet(length.toLong()).toFloat() / size)
                        start = next.getAndAdd(CHUNK_BYTES.toLong())
                    }
                }
            }
        }
    }

    private fun copyChunk(
        from: RemoteFile,
        into: FileChannel,
        buffer: ByteArray,
        start: Long,
        length: Int,
    ) {
        var done = 0
        while (done < length) {
            val read = from.read(buffer, start + done, 0, length - done)
            // The file became shorter while it was being copied.
            if (read <= 0) throw IOException("Unexpected end of file")
            val bytes = ByteBuffer.wrap(buffer, 0, read)
            while (bytes.hasRemaining()) done += into.write(bytes, start + done)
        }
    }

    private fun diskShare(path: SmbPath): DiskShare =
        session.connectShare(path.share) as? DiskShare
            ?: throw IOException("Not a shared folder: ${path.share}")

    // Interruptible, so that cancelling does not wait for a server that stopped answering.
    private suspend fun <T> request(block: () -> T): T = runInterruptible(ioDispatcher, block)

    private val SmbPath.remotePath: String
        get() = path.replace('/', '\\')

    private companion object {
        const val DISK_SHARE = 0
        const val HIDDEN_SHARE_SUFFIX = "$"
        const val PARALLEL_READS = 4
        const val CHUNK_BYTES = 1024 * 1024
    }
}

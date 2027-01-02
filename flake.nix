{
  description = "Mochifolium, an EPUB and PDF reader for Android";

  inputs = {
    nixpkgs.url = "github:nixos/nixpkgs?ref=nixpkgs-unstable";
    flake-utils.url = "github:numtide/flake-utils";
    treefmt-nix = {
      url = "github:numtide/treefmt-nix";
      inputs.nixpkgs.follows = "nixpkgs";
    };
    git-hooks = {
      url = "github:cachix/git-hooks.nix";
      inputs.nixpkgs.follows = "nixpkgs";
    };
  };

  outputs =
    {
      self,
      nixpkgs,
      treefmt-nix,
      flake-utils,
      git-hooks,
    }:
    flake-utils.lib.eachDefaultSystem (
      system:
      let
        pkgs = import nixpkgs {
          inherit system;
          config = {
            # The Android SDK is distributed under Google's license, so it is unfree and needs explicit acceptance.
            allowUnfree = true;
            android_sdk.accept_license = true;
          };
        };
        jdk = pkgs.jdk21;
        androidSdk =
          (pkgs.androidenv.composeAndroidPackages {
            platformVersions = [ "37.2" ];
            buildToolsVersions = [ "37.0.0" ];
          }).androidsdk;
        treefmt = treefmt-nix.lib.evalModule pkgs (
          { ... }:
          let
            rumdlConfig = (pkgs.formats.toml { }).generate "rumdl.toml" {
              # keep-sorted start
              MD004.style = "dash";
              MD007.indent = 4;
              MD007.style = "fixed";
              MD041.enabled = false;
              MD049.style = "underscore";
              MD050.style = "asterisk";
              MD055.style = "leading-and-trailing";
              MD060.enabled = true;
              MD060.style = "aligned";
              MD077.enabled = false;
              global.line_length = 0;
              # keep-sorted end
            };
          in
          {
            projectRootFile = "flake.nix";
            settings.global.excludes = [ ];
            settings.formatter.ktfmt.options = [ "--kotlinlang-style" ];
            settings.formatter.rumdl-format.options = [
              "--config"
              (toString rumdlConfig)
            ];
            programs = {
              # keep-sorted start block=yes
              keep-sorted.enable = true;
              ktfmt.enable = true;
              nixfmt.enable = true;
              rumdl-format.enable = true;
              toml-sort.enable = true;
              yamlfmt = {
                enable = true;
                settings = {
                  formatter = {
                    type = "basic";
                    retain_line_breaks_single = true;
                  };
                };
              };
              # keep-sorted end
            };
          }
        );
        pre-commit-check = git-hooks.lib.${system}.run {
          src = ./.;
          package = pkgs.prek;
          hooks = {
            adrs-doctor = {
              enable = true;
              name = "adrs-doctor";
              entry = "${pkgs.lib.getExe pkgs.adrs} doctor --warnings-as-errors";
              files = "^doc/adr/.*\\.md$";
              pass_filenames = false;
            };
            gitleaks.enable = true;
            gitleaks-push = {
              enable = true;
              name = "gitleaks";
              entry = "${pkgs.lib.getExe pkgs.gitleaks} git --no-banner --redact";
              pass_filenames = false;
              stages = [ "pre-push" ];
            };
            treefmt = {
              enable = true;
              packageOverrides.treefmt = treefmt.config.build.wrapper;
              stages = [ "pre-push" ];
            };
          };
        };
        devPackages = rec {
          # keep-sorted start block=yes
          actions = with pkgs; [
            actionlint
            ghalint
            zizmor
          ];
          # keep-sorted end
          default = [
            pkgs.adrs
            treefmt.config.build.wrapper
          ]
          ++ actions;
        };
      in
      {
        # keep-sorted start block=yes
        checks = {
          # keep-sorted start
          actions =
            pkgs.runCommand "check-actions"
              {
                buildInputs = with pkgs; [
                  actionlint
                  ghalint
                  zizmor
                ];
                src = self;
              }
              ''
                cd $src
                # The sandboxed source has no .git, so actionlint cannot discover its config by itself.
                actionlint -config-file .github/actionlint.yaml .github/**/*.{yaml,yml}
                ghalint run
                zizmor .github/workflows .github/actions
                touch $out
              '';
          formatting = treefmt.config.build.check self;
          pre-commit = pre-commit-check;
          renovate =
            pkgs.runCommand "validate-renovate-config"
              {
                buildInputs = with pkgs; [
                  renovate
                ];
                src = self;
              }
              ''
                cd $src
                renovate-config-validator --strict renovate.json5
                touch $out
              '';
          # keep-sorted end
        };
        devShells =
          let
            toolShells = pkgs.lib.pipe devPackages [
              (pkgs.lib.attrsets.mapAttrs (
                name: buildInputs:
                pkgs.mkShell {
                  buildInputs = buildInputs ++ pre-commit-check.enabledPackages;
                  inherit (pre-commit-check) shellHook;
                }
              ))
            ];
          in
          toolShells
          // {
            # Gradle locates the SDK and JDK through these variables, which plain buildInputs do not export.
            default = pkgs.mkShell {
              inputsFrom = [ toolShells.default ];
              packages = [
                androidSdk
                jdk
                # pkgs.gradle is still Gradle 8, which is too old for the Android Gradle plugin.
                pkgs.gradle_9
              ];
              ANDROID_HOME = "${androidSdk}/libexec/android-sdk";
              # The Android Gradle plugin refuses to build when this names another SDK, and GitHub's runners set it to their own.
              ANDROID_SDK_ROOT = "${androidSdk}/libexec/android-sdk";
              JAVA_HOME = jdk.home;
            };
          };
        formatter = treefmt.config.build.wrapper;
        # keep-sorted end
      }
    );
}

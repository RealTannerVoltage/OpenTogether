FROM mcr.microsoft.com/devcontainers/base:ubuntu-24.04

# packaging tools go in the image, so every codespace does not have to
# apt-get its way through life at creation time, one layer, one update,
# lists evicted after so the layer stays slim
USER root
RUN apt-get update \
    && apt-get install -y --no-install-recommends fakeroot rpm zstd libarchive-tools gh \
    && rm -rf /var/lib/apt/lists/*
USER vscode

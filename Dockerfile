FROM ubuntu:latest
LABEL authors="pbabus"

ENTRYPOINT ["top", "-b"]
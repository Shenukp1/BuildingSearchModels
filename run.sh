#!/usr/bin/env sh
# Builds the Docker image, then runs tests or a main class inside it.

set -e

IMAGE="cpsc433"
CACHE="cpsc433-m2-cache"   # keeps Maven downloads between runs(beauty of caching)

if [ "$1" = "run" ] && [ -n "$2" ]; then
    MAIN_CLASS="$2"
    shift 2 # drop "run" and the class name so $* holds only the program args
    docker build -t "$IMAGE" .
    docker run --rm -v "$CACHE:/root/.m2" "$IMAGE" mvn exec:java -Dexec.mainClass="$MAIN_CLASS" -Dexec.args="$*"

elif [ "$1" = "debug" ] && [ -n "$2" ]; then
    MAIN_CLASS="$2"
    shift 2 # drop "debug" and the class name so $@ holds only the program args
    docker build -t "$IMAGE" .
    docker run --rm -it "$IMAGE" jdb -sourcepath src/main/java -classpath target/classes "$MAIN_CLASS" "$@"

elif [ "$1" = "test" ] && [ -n "$2" ]; then
    docker build -t "$IMAGE" .
    docker run --rm -v "$CACHE:/root/.m2" "$IMAGE" mvn test -Dtest="$2"

elif [ "$1" = "test" ]; then
    docker build -t "$IMAGE" .
    docker run --rm -v "$CACHE:/root/.m2" "$IMAGE" mvn test

else
    echo "Usage:"
    echo "  ./run.sh test                           run all tests"
    echo "  ./run.sh test MyTest                    run one test class"
    echo "  ./run.sh run my.package.Main [args...]  run a class with a main method"
    echo "  ./run.sh debug my.package.Main [args...] debug a class interactively with jdb"
    exit 1
fi

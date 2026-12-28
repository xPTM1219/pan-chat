# pan-chat
This repo contains various languages for the Pan chat, just for fun.
The idea is to add different languages just because, while satisfying
the need of text transferring between PCs locally.

## Java

The Java version is one program named PanChat with the server and the
client in the same jar. It uses Java 21 and Maven.

```sh
mvn -f java/pom.xml package        # makes java/target/PanChat.jar
java -jar java/target/PanChat.jar  # start the program
mvn -f java/pom.xml exec:java      # alternative start with the exec plugin
```

At start, select `Server` or `Chat` and enter a user name. Start one
instance as Server, then start one or more instances as Chat and use the
server IP address (`127.0.0.1` for the same computer). TCP port 8888 must
be open on the server host.

## Legacy

This chat was developed years ago with the purpose of transferring text between
computers without having to use SSH or connect directly to specific PCs.

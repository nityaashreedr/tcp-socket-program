# QueueFlow

QueueFlow is a Java TCP client-server application for managing a simple service queue. Clients can request a token and check queue information. The server tracks waiting tokens and lets an administrator call the next token.

## Features

- Multiple clients can connect to the server at the same time.
- Each `TOKEN` request receives a unique token number, starting at `101`.
- Clients can view the current serving token, number of people waiting, and estimated wait. 
- Clients can check the position and estimated wait for a token.
- The server broadcasts queue updates and the currently served token to connected clients.
- An administrator can advance the queue or stop the server from the server console.

## Requirements

- Java Development Kit (JDK) installed.
- A terminal or command prompt.

Check that Java is available:

```bash
java -version
javac -version
```

## Compile

From the project directory, compile both source files:

```bash
javac Server.java Client.java
```

## Run

Start the server in one terminal:

```bash
java Server
```

The server listens on port `8080`.

Open a second terminal in the same project directory and start a client:

```bash
java Client
```

Run `java Client` in additional terminals to connect more clients. The client currently connects to `127.0.0.1` (the same computer as the server).

## Client commands

| Command | Description |
| --- | --- |
| `TOKEN` | Request a new queue token. |
| `STATUS` | Show the token being served, waiting count, and estimated wait. |
| `CHECK <token>` | Check a token's position and estimated wait, for example `CHECK 101`. |
| `EXIT` | Disconnect from the server. |

The estimated service time is configured as five minutes per person ahead in the queue. Estimates are based on the current queue and do not account for changes after they are displayed.

## Server administrator commands

Type these in the terminal running `java Server`:

| Command | Description |
| --- | --- |
| `NEXT` | Serve the next waiting token and notify connected clients. |
| `STATUS` | Print the current queue status in the server terminal. |
| `STOP` | Stop accepting client connections and shut down the server. |

## How it works

The server opens a TCP socket on port `8080` and accepts client connections. Each connection is handled by its own thread. Clients send newline-delimited text commands, and the server replies with newline-delimited messages encoded as UTF-8. A separate receiver thread in the client prints incoming server messages while the client remains ready for input.

The server stores waiting tokens in a queue. Token creation and queue updates are synchronized so concurrent client requests can safely update shared queue state. When the administrator enters `NEXT`, the server removes the first waiting token, marks it as currently served, and broadcasts the update.

## Source files

- `Server.java` — TCP server, queue state, client connection handling, and administrator console.
- `Client.java` — interactive TCP client for sending commands and receiving server messages.

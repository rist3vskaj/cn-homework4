# MyDrive HW4 (Java + Netty)

TCP client-server file synchronization with multi-user storage, parallel uploads, and switchable DMA/non-DMA transfer mode.

## Requirement Coverage (HW4)

- TCP client-server communication: yes (`Netty NIO sockets`).
- Stable client ID between runs: yes (`userId` in `client.properties`).
- One-message file list (`name`, `size`, `checksum`): yes (`FILE_LIST`).
- One-message server diff response: yes (`SYNC_PLAN`).
- Upload missing/mismatched files only: yes.
- Multi-user storage on server by ID: yes (`storageRoot/<userId>`).
- Unlimited clients/connections at app logic level: yes (no hard caps on server).
- Client max parallel connections 1..32: yes (`maxConnections` clamped to `[1..32]`).
- Parallel multi-file transfer: yes (multiple TCP data connections).
- DMA and non-DMA modes: yes (`DefaultFileRegion` / `ChunkedFile`).
- Explicit byte-level protocol framing and reassembly: yes (`ByteToMessageDecoder`, length-prefix).
- Exact mirror after sync for flat directory: yes (upload needed files + delete stale server files).

## Build

```bash
mvn -Dmaven.repo.local=.m2 -DskipTests package
```

## Run server

```bash
mvn -Dmaven.repo.local=.m2 -DskipTests exec:java -Dexec.args="server server.properties"
```

## Run client

```bash
mvn -Dmaven.repo.local=.m2 -DskipTests exec:java -Dexec.args="client client.properties"
```

## Protocol messages (JSON over length-prefixed bytes)

- `HELLO` (`transferMode=CONTROL` or `DATA`)
- `HELLO_OK`
- `FILE_LIST`
- `SYNC_PLAN`
- `UPLOAD`
- `UPLOAD_OK` / `UPLOAD_CHECKSUM_MISMATCH`

All messages are sent as bytes in format:

- 4-byte big-endian length
- JSON payload bytes

File bytes are transferred as raw TCP stream after `UPLOAD` metadata.

## Demo helpers

- Generate 10 files x 100MB:
  - `bash scripts/generate-test-files.sh client-files 10 100`
- Compare DMA vs non-DMA:
  - `bash scripts/dma-benchmark.sh client.properties`

## Seminar Defense Runbook

1. Build:
   - `mvn -Dmaven.repo.local=.m2 -DskipTests package`
2. Start server:
   - `mvn -Dmaven.repo.local=.m2 -DskipTests exec:java -Dexec.args="server server.properties"`
3. Generate required dataset (10 files x 100MB):
   - `bash scripts/generate-test-files.sh client-files 10 100`
4. Start capture (example):
   - `sudo tcpdump -i any tcp port 9090 -w mydrive.pcap`
5. Run client sync:
   - `mvn -Dmaven.repo.local=.m2 -DskipTests exec:java -Dexec.args="client client.properties"`
6. Demonstrate parallel transfer:
   - set `maxConnections=1`, run sync on changed files
   - set `maxConnections=8` (or 16), run again and compare timing
7. Demonstrate DMA comparison:
   - `bash scripts/dma-benchmark.sh client.properties`
8. Open `mydrive.pcap` in Wireshark and capture MSS, Window, slow start, congestion observations.

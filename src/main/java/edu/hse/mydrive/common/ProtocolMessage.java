package edu.hse.mydrive.common;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public final class ProtocolMessage {
    public String type;
    public String userId;
    public String fileName;
    public Long fileSize;
    public String checksum;
    public Integer maxConnections;
    public String transferMode;
    public List<FileMeta> files;

    public static final class FileMeta {
        public String name;
        public long size;
        public String checksum;

        public FileMeta() {
        }

        public FileMeta(String name, long size, String checksum) {
            this.name = name;
            this.size = size;
            this.checksum = checksum;
        }
    }
}

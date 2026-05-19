package com.sjdscxz.logparser;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.*;
import java.nio.file.*;

import static org.junit.jupiter.api.Assertions.*;

class LogParserCliTest {

    static final String SAMPLE = """
            2024-09-21 10:15:23.456  INFO 1234 --- [main] c.sjd.App : starting
            2024-09-21 10:15:24.001  WARN 1234 --- [main] c.sjd.Db  : slow query 800ms
            2024-09-21 10:15:24.500 ERROR 1234 --- [http-1] c.sjd.Api : NullPointerException
            not a log line at all
            2024-09-21 10:15:25.000  INFO 1234 --- [main] c.sjd.App : ready
            """;

    @Test
    void summaryOnWarnAndAbove(@TempDir Path dir) throws Exception {
        Path in = dir.resolve("app.log"); Files.writeString(in, SAMPLE);
        Path out = dir.resolve("out.txt");
        int code = new CommandLine(new LogParserCli()).execute(
                "-i", in.toString(), "-o", out.toString(), "-f", "summary", "-l", "WARN");
        assertEquals(0, code);
        String result = Files.readString(out);
        assertTrue(result.contains("Total matching lines: 2"));
        assertTrue(result.contains("WARN"));
        assertTrue(result.contains("ERROR"));
    }

    @Test
    void csvFormatProducesHeader(@TempDir Path dir) throws Exception {
        Path in = dir.resolve("app.log"); Files.writeString(in, SAMPLE);
        Path out = dir.resolve("out.csv");
        int code = new CommandLine(new LogParserCli()).execute(
                "-i", in.toString(), "-o", out.toString(), "-f", "csv");
        assertEquals(0, code);
        String result = Files.readString(out);
        assertTrue(result.startsWith("timestamp,level,pid,thread,logger,message"));
        assertTrue(result.contains("NullPointerException"));
    }

    @Test
    void infoLevelIncludesEverything(@TempDir Path dir) throws Exception {
        Path in = dir.resolve("app.log"); Files.writeString(in, SAMPLE);
        Path out = dir.resolve("out.txt");
        new CommandLine(new LogParserCli()).execute(
                "-i", in.toString(), "-o", out.toString(), "-l", "INFO");
        assertTrue(Files.readString(out).contains("Total matching lines: 4"));
    }
}

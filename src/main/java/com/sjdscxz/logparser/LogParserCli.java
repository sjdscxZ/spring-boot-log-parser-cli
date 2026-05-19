package com.sjdscxz.logparser;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Command(
        name = "log-parser",
        mixinStandardHelpOptions = true,
        version = "log-parser 0.1.0",
        description = "Parse Spring Boot log files; emit error/warning summaries in CSV or JSON."
)
public class LogParserCli implements Callable<Integer> {

    /** Spring Boot default log format: 2024-09-21 10:15:23.456  INFO 1234 --- [main] c.sjd.App : message */
    private static final Pattern LINE = Pattern.compile(
            "^(?<ts>\\d{4}-\\d{2}-\\d{2}[ T]\\d{2}:\\d{2}:\\d{2}[.,]?\\d*)\\s+" +
            "(?<level>TRACE|DEBUG|INFO|WARN|ERROR|FATAL)\\s+" +
            "(?<pid>\\d+)\\s+---\\s+" +
            "\\[(?<thread>[^]]+)]\\s+" +
            "(?<logger>\\S+)\\s+:\\s+" +
            "(?<msg>.*)$"
    );

    @Option(names = {"-i", "--input"}, description = "Input log file (default: stdin)") File input;
    @Option(names = {"-o", "--output"}, description = "Output file (default: stdout)") File output;
    @Option(names = {"-f", "--format"}, description = "csv | json | summary", defaultValue = "summary") String format;
    @Option(names = {"-l", "--level"}, description = "Min level: TRACE|DEBUG|INFO|WARN|ERROR", defaultValue = "WARN") String minLevel;

    @Override
    public Integer call() throws Exception {
        List<LogLine> matched = new ArrayList<>();
        try (Stream<String> lines = (input == null
                ? new BufferedReader(new InputStreamReader(System.in)).lines()
                : Files.lines(input.toPath()))) {
            int minOrd = levelOrdinal(minLevel.toUpperCase(Locale.ROOT));
            lines.forEach(line -> {
                Matcher m = LINE.matcher(line);
                if (m.matches() && levelOrdinal(m.group("level")) >= minOrd) {
                    matched.add(new LogLine(
                            m.group("ts"), m.group("level"), Integer.parseInt(m.group("pid")),
                            m.group("thread"), m.group("logger"), m.group("msg")));
                }
            });
        }
        try (PrintWriter w = output == null
                ? new PrintWriter(new OutputStreamWriter(System.out))
                : new PrintWriter(new FileWriter(output))) {
            switch (format.toLowerCase(Locale.ROOT)) {
                case "csv"     -> writeCsv(matched, w);
                case "json"    -> writeJson(matched, w);
                default        -> writeSummary(matched, w);
            }
        }
        return 0;
    }

    static int levelOrdinal(String l) {
        return switch (l) {
            case "TRACE" -> 0; case "DEBUG" -> 1; case "INFO" -> 2;
            case "WARN"  -> 3; case "ERROR" -> 4; case "FATAL" -> 5;
            default -> 0;
        };
    }

    private void writeCsv(List<LogLine> rows, Appendable out) throws IOException {
        try (CSVPrinter p = new CSVPrinter(out, CSVFormat.DEFAULT
                .builder().setHeader("timestamp", "level", "pid", "thread", "logger", "message").build())) {
            for (LogLine r : rows) p.printRecord(r.ts, r.level, r.pid, r.thread, r.logger, r.msg);
        }
    }

    private void writeJson(List<LogLine> rows, Writer out) throws IOException {
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out, rows);
    }

    private void writeSummary(List<LogLine> rows, PrintWriter out) {
        Map<String, Long> byLevel = new LinkedHashMap<>();
        Map<String, Long> byLogger = new LinkedHashMap<>();
        for (LogLine r : rows) {
            byLevel.merge(r.level, 1L, Long::sum);
            byLogger.merge(r.logger, 1L, Long::sum);
        }
        out.println("Total matching lines: " + rows.size());
        out.println("By level:");
        byLevel.forEach((k, v) -> out.printf("  %-6s %d%n", k, v));
        out.println("Top 5 loggers:");
        byLogger.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .forEach(e -> out.printf("  %5d  %s%n", e.getValue(), e.getKey()));
    }

    public record LogLine(String ts, String level, int pid, String thread, String logger, String msg) {}

    public static void main(String[] args) {
        int code = new CommandLine(new LogParserCli()).execute(args);
        System.exit(code);
    }
}

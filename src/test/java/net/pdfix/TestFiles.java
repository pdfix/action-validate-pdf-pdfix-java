package net.pdfix;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/** Test PDFs in resources/ and helpers to run the application and read its output. */
final class TestFiles {
  static final Path RESOURCES = Paths.get(System.getProperty("user.dir"), "resources");
  /** One duplicate MCID 0 on page 1 ("Multi-Platform PDF Library SDK"). */
  static final String TEST_PDF = RESOURCES.resolve("test.pdf").toString();
  /** 40 duplicate MCIDs. */
  static final String TEST1_PDF = RESOURCES.resolve("test1.pdf").toString();
  /** test.pdf encrypted with user password "secret". */
  static final String ENCRYPTED_PDF = RESOURCES.resolve("test_encrypted.pdf").toString();

  private TestFiles() {}

  /** Result of one run of the application: exit code, report (stdout) and log (stderr). */
  static final class Run {
    final int exitCode;
    final String report;
    final String log;

    Run(int exitCode, String report, String log) {
      this.exitCode = exitCode;
      this.report = report;
      this.log = log;
    }
  }

  static Run run(String... args) {
    ByteArrayOutputStream report = new ByteArrayOutputStream();
    ByteArrayOutputStream log = new ByteArrayOutputStream();
    Logger.setStream(new PrintStream(log, true, StandardCharsets.UTF_8));
    try {
      int exitCode = App.run(args, new PrintStream(report, true, StandardCharsets.UTF_8));
      return new Run(exitCode, report.toString(StandardCharsets.UTF_8), stripColors(log.toString(StandardCharsets.UTF_8)));
    } finally {
      Logger.setStream(System.err);
    }
  }

  static String stripColors(String text) {
    return text.replaceAll("\u001B\\[[0-9;]*m", "");
  }

  /** First bytes of test.pdf: starts like a PDF but cannot be opened. */
  static File damagedPdf(Path folder) throws IOException {
    byte[] bytes = Files.readAllBytes(Paths.get(TEST_PDF));
    Path damaged = folder.resolve("damaged.pdf");
    Files.write(damaged, java.util.Arrays.copyOf(bytes, 2000));
    return damaged.toFile();
  }
}

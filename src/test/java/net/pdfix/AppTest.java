package net.pdfix;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class AppTest {
  @TempDir
  Path folder;

  @Test
  void reportsDuplicateMcid() {
    TestFiles.Run run = TestFiles.run("duplicate-mcid", "-i", TestFiles.TEST_PDF);
    assertEquals(1, run.exitCode);
    assertTrue(run.report.contains("File: " + TestFiles.TEST_PDF));
    assertTrue(run.report.contains("Error: Duplicate MCID found"));
    assertTrue(run.report.contains("Content   : Multi-Platform PDF Library SDK"));
    assertTrue(run.report.contains("Total 1 duplicate MCID(s) found"));
    assertFalse(run.report.contains("[INFO]"), "log lines must not be in the report");
    assertTrue(run.log.contains("[INFO] Processing started at: "));
    assertTrue(run.log.contains("[INFO] Processing finished at: "));
  }

  @Test
  void boundingBoxUsesDecimalPoint() {
    Locale locale = Locale.getDefault();
    Locale.setDefault(Locale.forLanguageTag("sk-SK"));
    try {
      TestFiles.Run run = TestFiles.run("duplicate-mcid", "-i", TestFiles.TEST_PDF);
      assertTrue(run.report.contains("BBox      : [178.32, 733.28, 418.06, 748.27]"), run.report);
    } finally {
      Locale.setDefault(locale);
    }
  }

  @Test
  void exitCodeIsNumberOfDuplicates() {
    assertEquals(40, TestFiles.run("duplicate-mcid", "-i", TestFiles.TEST1_PDF).exitCode);
  }

  @Test
  void helpPrintsUsage() {
    TestFiles.Run run = TestFiles.run("--help");
    assertEquals(0, run.exitCode);
    assertTrue(run.report.contains("Usage:"));
    assertTrue(run.report.contains("--password"));
  }

  @Test
  void argumentErrorIsLoggedWithoutProcessing() {
    TestFiles.Run run = TestFiles.run("duplicate-mcid", "-x");
    assertEquals(ExitCodes.ARG_GENERAL, run.exitCode);
    assertTrue(run.log.contains("[ERROR] " + ExitCodes.ARG_GENERAL_MESSAGE + " Unexpected argument -x"));
    assertFalse(run.log.contains("Processing started"));
  }

  @Test
  void missingInputAndFolder() {
    TestFiles.Run run = TestFiles.run("duplicate-mcid", "-i", folder.resolve("missing.pdf").toString());
    assertEquals(ExitCodes.ARG_INPUT_NOT_PDF, run.exitCode);
    assertTrue(run.log.contains("Processing finished at: "));
    assertEquals(ExitCodes.ARG_FOLDER_NOT_EXISTS,
        TestFiles.run("duplicate-mcid", "-d", folder.resolve("missing").toString()).exitCode);
  }

  @Test
  void invalidPdfLogsSdkErrorOnOwnLine() throws Exception {
    File notPdf = Files.writeString(folder.resolve("not.pdf"), "not a pdf").toFile();
    TestFiles.Run run = TestFiles.run("duplicate-mcid", "-i", notPdf.getPath());
    assertEquals(ExitCodes.PDFIX_FAILED_TO_OPEN, run.exitCode);
    assertTrue(run.log.contains("[ERROR] " + ExitCodes.PDFIX_FAILED_TO_OPEN_MESSAGE + " " + notPdf.getPath() + "\n"));
    assertTrue(run.log.contains("[ERROR] PDFix SDK error 30: Invalid PDF document.\n"), run.log);

    assertEquals(ExitCodes.PDFIX_FAILED_TO_OPEN,
        TestFiles.run("duplicate-mcid", "-i", TestFiles.damagedPdf(folder).getPath()).exitCode);
  }

  @Test
  void encryptedPdfNeedsPassword() {
    TestFiles.Run run = TestFiles.run("duplicate-mcid", "-i", TestFiles.ENCRYPTED_PDF);
    assertEquals(ExitCodes.PDFIX_PASSWORD, run.exitCode);
    assertTrue(run.log.contains("[ERROR] PDFix SDK error 34: "), run.log);
    assertEquals(ExitCodes.PDFIX_PASSWORD,
        TestFiles.run("duplicate-mcid", "-i", TestFiles.ENCRYPTED_PDF, "--password", "wrong").exitCode);
    assertEquals(1, TestFiles.run("duplicate-mcid", "-i", TestFiles.ENCRYPTED_PDF, "--password", "secret").exitCode);
  }

  @Test
  void directorySumsPdfFilesAndSkipsOthers() throws Exception {
    Path sub = Files.createDirectories(folder.resolve("sub"));
    Files.copy(Paths.get(TestFiles.TEST_PDF), folder.resolve("b.pdf"));
    Files.copy(Paths.get(TestFiles.TEST1_PDF), sub.resolve("a.PDF"));
    Files.writeString(folder.resolve("notes.txt"), "x");

    List<File> files = App.collectPdfFiles(folder.toString());
    assertEquals(2, files.size());
    assertTrue(files.get(0).getAbsolutePath().compareTo(files.get(1).getAbsolutePath()) < 0);

    TestFiles.Run run = TestFiles.run("duplicate-mcid", "-d", folder.toString());
    assertEquals(41, run.exitCode);
    assertFalse(run.report.contains("notes.txt"));
  }

  @Test
  void directoryContinuesAfterFileError() throws Exception {
    Files.copy(Paths.get(TestFiles.TEST_PDF), folder.resolve("b.pdf"), StandardCopyOption.REPLACE_EXISTING);
    TestFiles.damagedPdf(folder);
    TestFiles.Run run = TestFiles.run("duplicate-mcid", "-d", folder.toString());
    assertEquals(ExitCodes.PDFIX_FAILED_TO_OPEN, run.exitCode);
    assertTrue(run.report.contains("Total 1 duplicate MCID(s) found"));
  }

  @Test
  void emptyDirectory() {
    TestFiles.Run run = TestFiles.run("duplicate-mcid", "-d", folder.toString());
    assertEquals(0, run.exitCode);
    assertTrue(run.log.contains("[WARNING] No PDF documents found in the folder"));
  }

  @Test
  void progressIsSpreadOverFiles() {
    assertEquals(90f, App.progressStep(1));
    assertEquals(10f, App.progressStep(9));
    assertEquals(0f, App.progressStep(0));
    TestFiles.Run run = TestFiles.run("duplicate-mcid", "-i", TestFiles.TEST_PDF);
    Matcher matcher = Pattern.compile("(\\d+)%").matcher(run.log);
    int last = 0;
    while (matcher.find()) {
      int percent = Integer.parseInt(matcher.group(1));
      assertTrue(percent >= last && percent <= 100, run.log);
      last = percent;
    }
    assertEquals(100, last);
  }
}

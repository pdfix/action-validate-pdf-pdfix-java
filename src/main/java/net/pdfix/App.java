package net.pdfix;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class App {
  private static String VERSION = "1.0.0";
  private static String APP_NAME = "Validate PDF Accessibility";

  private static final String SEPARATOR =
      "===============================================================================";

  public static void main(String[] args) {
    System.exit(run(args, System.out));
  }

  /// @KA:action pdfix_generate_duplicate_mcid_report_to_txt
  /// @KA:desc Finds duplicate MCIDs (marked content identifiers) in the page content of a tagged PDF and saves a report
  /// as a TXT file. Every piece of tagged content has an MCID that a tag points to; when two pieces on one page share
  /// an MCID, assistive technology cannot tell which tag they belong to. The report lists every duplicate with its
  /// page, object type, bounding box and text, and warns about artifacts that have an MCID. The PDF itself is not
  /// changed.
  /// @KA:context Use it on a tagged PDF when an accessibility checker reports content that belongs to the wrong tag, or
  /// after editing tagged content, to find the content to fix. It checks only MCIDs, not other accessibility rules.
  /// Runs locally with Java (`java -jar`), which must be installed on your computer; nothing leaves your computer and
  /// no PDFix license is needed.
  /// @KA:param input_pdf
  /// @KA:desc Tagged PDF document to check. It is only read, never changed. An untagged PDF has no MCIDs and gives "No
  /// duplicate MCIDs found".
  /// @KA:problem "Input file must be an existing PDF document." (error 111)
  /// @KA:solution The file shown in the message was not found or does not have the `.pdf` extension. Select an existing
  /// PDF file.
  /// @KA:problem "Failed to open PDF document." and the next log line shows "PDFix SDK error 30" (error 120)
  /// @KA:solution The file is not a valid PDF or it is damaged. Open and save it again in a PDF editor and run the
  /// action again.
  /// @KA:problem "PDF document is password-protected. Remove the password with another action first." (error 121)
  /// @KA:solution The PDF needs a password to open. Remove the password with another action or in a PDF editor and
  /// run the action again. From the command line, pass the password with `--password`.
  /// @KA:param output_txt
  /// @KA:desc Text file where the report is saved. For every file the report has a `File:` line, one block per finding
  /// and a last line `Total N duplicate MCID(s) found` or `No duplicate MCIDs found`.
  /// @KA:logic Reading the report
  /// @KA:desc "Error: Duplicate MCID found" is content whose MCID was already used on the page; it is counted.
  /// "Warning: Artifact with MCID found" is an artifact that has an MCID, which may still be used by a tag; it is not
  /// counted. Each block shows the MCID, the page, the index of the page object in the page content, its type (text,
  /// path, image, shading, form), its bounding box in PDF points and up to 80 characters of its text, so you can find
  /// it in the Content panel.
  /// @KA:problem The report lists duplicate MCIDs.
  /// @KA:solution Two pieces of content share one MCID, so a tag points to both. Retag the affected content, for
  /// example remove the tags of the page and tag it again, and run the action again to check it.
  /// @KA:logic Result of the action
  /// @KA:desc The exit code is the number of duplicate MCIDs (0 to 100, more are shown as 100); all of them are a
  /// normal result and the report is saved. Errors have codes above 100: 110 to 112 wrong arguments, 120 and 121 the
  /// PDF cannot be opened, 101 an unexpected error. The log shows the error and, for PDFix SDK errors, the SDK error on
  /// its own line.
  /// @KA:problem "Failed to run the program." (error 101)
  /// @KA:solution An unexpected error happened in the action. Send the log to PDFix support.
  /// @KA:problem The action does not start and the log says that `java` was not found.
  /// @KA:solution The action runs with Java, which is not part of PDFix Desktop. Install Java 11 or newer and run the
  /// action again.
  /**
   * Run the application.
   *
   * @param args command line arguments
   * @param report stream for the report (standard output)
   * @return exit code: number of duplicate MCIDs (0-100) or an error code above 100
   */
  public static int run(String[] args, PrintStream report) {
    displayVersion();

    ArgumentParser.Arguments arguments;
    try {
      arguments = ArgumentParser.parse(args);
    } catch (ExpectedException e) {
      e.log();
      return e.getExitCode();
    }

    if (arguments.help) {
      printHelp(report);
      return 0;
    }

    // Measure the time it takes to process the input
    long startTime = System.currentTimeMillis();
    Logger.info("Processing started at: " + now());

    ConsoleProgressBar progressBar = null;
    try {
      ArgumentParser.check(arguments);

      progressBar = new ConsoleProgressBar("Gathering files");
      List<File> fileList = arguments.input.isEmpty()
          ? collectPdfFiles(arguments.directory)
          : List.of(new File(arguments.input));
      if (fileList.isEmpty()) {
        Logger.warning("No PDF documents found in the folder " + arguments.directory);
      }

      progressBar.update(10f);
      progressBar.setTitle("Processing files");
      float step = progressStep(fileList.size());

      int count = 0;
      int errorCode = 0;

      // Process each file; in a folder an error of one file does not stop the others
      for (File file : fileList) {
        report.println(SEPARATOR);
        try {
          count += processFile(file, arguments.password, report);
        } catch (ExpectedException e) {
          e.log();
          if (errorCode == 0) {
            errorCode = e.getExitCode();
          }
        }
        report.println(SEPARATOR + "\n");
        progressBar.update(step);
      }
      progressBar.setProgress(100f);
      progressBar.setTitle("Done");
      progressBar.waitUntilFinished();

      return errorCode != 0 ? errorCode : Math.min(count, ExitCodes.MAX_SUCCESS);
    } catch (ExpectedException e) {
      stopProgress(progressBar);
      e.log();
      return e.getExitCode();
    } catch (Exception e) {
      stopProgress(progressBar);
      Logger.error(ExitCodes.GENERAL_MESSAGE);
      Logger.exception(e);
      return ExitCodes.GENERAL_ERROR;
    } finally {
      double elapsed = (System.currentTimeMillis() - startTime) / 1000.0;
      Logger.info(String.format(
          Locale.ROOT, "Processing finished at: %s. Elapsed time: %.2f seconds", now(), elapsed));
    }
  }

  /** Progress per file: files share 10-100 %. */
  static float progressStep(int files) {
    return files == 0 ? 0f : 90f / files;
  }

  private static void printHelp(PrintStream out) {
    out.println("Usage:");
    out.println("  java -jar net.pdfix.validate-pdf-" + VERSION + ".jar duplicate-mcid [arguments]");
    out.println("");
    out.println("Operations:");
    out.println("  duplicate-mcid    : Validate and report duplicate MCID entries in the tagged content");
    out.println("");
    out.println("Arguments (exactly one of -i and -d):");
    out.println("  -i <file>         : Path to a PDF file to process");
    out.println("  -d <directory>    : Path to a directory to process (all .pdf files, also in subfolders)");
    out.println("  --password <pw>   : Password to open encrypted PDF documents");
  }

  private static void stopProgress(ConsoleProgressBar progressBar) {
    if ((progressBar != null) && progressBar.isRunning()) {
      try {
        progressBar.stop();
      } catch (InterruptedException ignored) {
        Thread.currentThread().interrupt();
      }
    }
  }

  private static void displayVersion() {
    Properties properties = new Properties();
    try (InputStream stream = App.class.getClassLoader().getResourceAsStream("version.properties")) {
      properties.load(stream);
      VERSION = properties.getProperty("project.version");
      APP_NAME = properties.getProperty("project.name");
      Logger.info(APP_NAME + " v" + VERSION);
    } catch (IOException | NullPointerException e) {
      Logger.warning("Error reading version information.");
    }
  }

  private static String now() {
    return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
  }

  /** All files with the .pdf extension in the folder and its subfolders, sorted by path. */
  static List<File> collectPdfFiles(String directoryPath) throws IOException {
    try (Stream<Path> paths = Files.walk(Paths.get(directoryPath))) {
      return paths
          .map(Path::toFile)
          .filter(ArgumentParser::isPdfFile)
          .sorted(Comparator.comparing(File::getAbsolutePath))
          .collect(Collectors.toCollection(ArrayList::new));
    }
  }

  private static int processFile(File file, String password, PrintStream report) throws Exception {
    report.println("File: " + file.getPath());

    int count = FindDuplicateMcid.checkDuplicateMcid(file.getAbsolutePath(), password, report);
    if (count == 0) {
      report.println("No duplicate MCIDs found");
    } else {
      report.println(String.format("Total %d duplicate MCID(s) found", count));
    }
    return count;
  }
}

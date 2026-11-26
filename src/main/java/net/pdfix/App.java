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

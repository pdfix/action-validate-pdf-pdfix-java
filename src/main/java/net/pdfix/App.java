package net.pdfix;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;

public class App {
  private static String VERSION = "1.0.0";
  private static String APP_NAME = "Validate PDF Accessibility";
  private static String OP_DUPLICATE_MCID = "OP_DUPLICATE_MCID";


  public static boolean isPDFFile(String filePath) {
    File file = new File(filePath);

    if (!file.exists() || !file.isFile()) {
      Logger.warning("File does not exist or is not a regular file: " + filePath);
      return false;
    }

    try (FileInputStream fis = new FileInputStream(file)) {
      byte[] buffer = new byte[5];
      int bytesRead = fis.read(buffer);

      if (bytesRead < 5) {
        Logger.warning("File is too small to be a valid PDF: " + filePath);
        return false;
      }

      String fileSignature = new String(buffer, "UTF-8");
      return "%PDF-".equals(fileSignature);
    } catch (IOException e) {
      Logger.error("Error reading file: " + e.getMessage());
      return false;
    }
  }

  public static void main(String[] args) throws Exception {
    displayVersion();

    String inputFile = "";
    String inputDirectory = "";
    String last = "";

    String op = "";

    ConsoleProgressBar progressBar = null;

    try {
      // Parse arguments
      for (String s : args) {
        if (last.isEmpty()) {
          if (s.equals("--help")) {
            System.out.println("Usage:");
            System.out.println("  java -jar net.pdfix.validate-pdf-" + VERSION + ".jar [operation] [arguments]");
            System.out.println("");
            System.out.println("Operations:");
            System.out.println("  duplicate-mcid    : Validate and report duplicate MCID entries in the tagged content");
            System.out.println("");
            System.out.println("Arguments:");
            System.out.println("  -i <file>         : Path to a PDF file to process");
            System.out.println("  -d <directory>    : Path to a directory to process");
            return;
          } else if (s.equals("-i") || s.equals("--input")) {
            last = "-i";
          } else if (s.equals("-d") || s.equals("--directory")) {
            last = "-d";
          } else if (s.equals("duplicate-mcid")) {
            op = OP_DUPLICATE_MCID;
          } else {
            throw new RuntimeException("Unexpected argument " + s);
          }
        } else {
          // expected parameter name in last
          if (last.equals("-i")) {
            inputFile = s;
          } else if (last.equals("-d")) {
            inputDirectory = s;
          }
          last = ""; // reset last after parameter is set
        }
      }

      if (op.isEmpty()) {
        throw new RuntimeException("Missing operation argument. See --help");
      }

      // Measure the time it takes to process the input
      long startTime = System.currentTimeMillis();
      Logger.info("Processing started at: " + now());

      progressBar = new ConsoleProgressBar("Gathering files");

      List<File> fileList = new ArrayList<>();
      if (!inputFile.isEmpty()) {
        fileList.add(new File(inputFile));
      } else if (!inputDirectory.isEmpty()) {
        fileList = collectFiles(inputDirectory);
      }

      // Sort the files
      Collections.sort(fileList, new Comparator<File>() {
        @Override
        public int compare(File f1, File f2) {
          // Compare file paths first
          int pathComparison = f1.getAbsolutePath().compareTo(f2.getAbsolutePath());

          // If paths are the same, compare file names
          if (pathComparison == 0) {
            return f1.getName().compareTo(f2.getName());
          }
          return pathComparison;
        }
      });

      progressBar.update(10f);
      progressBar.setTitle("Processing files");
      float step = fileList.size() / 90f;

      int count = 0;

      // Process each file
      for (File file : fileList) {
        System.out.println("===============================================================================");
        try {
          if (op == OP_DUPLICATE_MCID) {
            count += processFile(file);
          }
        } catch (ExpectedException e) {
          e.log();
        } catch (Exception e) {
          Logger.error(e.getLocalizedMessage());
        }
        System.out.println("===============================================================================\n");
        progressBar.update(step);
      }
      progressBar.setProgress(100f);
      progressBar.setTitle("Done");
      progressBar.waitUntilFinished();

      double elapsed = (System.currentTimeMillis() - startTime) / 1000.0;
      Logger.info(String.format(java.util.Locale.ROOT, "Processing finished at: %s. Elapsed time: %.2f seconds", now(), elapsed));

      System.exit(Math.min(count, ExitCodes.MAX_SUCCESS));
    } catch (Exception e) {
      if ((progressBar != null) && progressBar.isRunning()) {
        progressBar.stop();
      }

      Logger.error(ExitCodes.GENERAL_MESSAGE);
      Logger.error(e.getLocalizedMessage());
      System.exit(ExitCodes.GENERAL_ERROR);
    }

  }


  private static void displayVersion() {
    Properties properties = new Properties();
    try {
      properties.load(App.class.getClassLoader().getResourceAsStream("version.properties"));
      VERSION = properties.getProperty("project.version");
      APP_NAME = properties.getProperty("project.name");
      Logger.info(APP_NAME + " v" + VERSION);
    } catch (IOException e) {
      Logger.warning("Error reading version information.");
    }
  }

  private static String now() {
    return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
  }

  // Collects all files from the specified directory
  private static List<File> collectFiles(String directoryPath) {
    List<File> fileList = new ArrayList<>();
    try {
      Files.walk(Paths.get(directoryPath))
          .filter(Files::isRegularFile) // Include only regular files (not directories)
          .forEach(path -> fileList.add(path.toFile()));
    } catch (IOException e) {
      Logger.error("Error reading files: " + e.getMessage());
    }
    return fileList;
  }

  private static int processFile(File file) throws Exception {
    // Process single file
    System.out.println("File: " + file.getPath() + "");

    if (!isPDFFile(file.getAbsolutePath())) {
      Logger.warning("Not a PDF file: " + file.getPath());
      return 0;
    }

    int count = FindDuplicateMcid.checkDuplicateMcid(file.getAbsolutePath());
    if (count == 0) {
      System.out.println("No duplicate MCIDs found");
    } else {
      System.out.println(String.format("Total %d duplicate MCID(s) found", count));
    }
    return count;
  }
}
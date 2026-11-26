package net.pdfix;

import java.io.File;
import java.util.Locale;

/**
 * Parses and checks the command line arguments.
 */
public final class ArgumentParser {
  public static final String OP_DUPLICATE_MCID = "duplicate-mcid";

  private ArgumentParser() {}

  /** Parsed command line arguments. */
  public static final class Arguments {
    public boolean help = false;
    public String operation = "";
    public String input = "";
    public String directory = "";
    public String password = "";
  }

  /**
   * Parse the command line.
   *
   * @param args command line arguments
   * @return parsed arguments
   * @throws ExpectedException ARG_GENERAL for an unknown argument, a missing value, a missing operation
   *     or when not exactly one of -i and -d is given
   */
  public static Arguments parse(String[] args) throws ExpectedException {
    Arguments arguments = new Arguments();
    for (int i = 0; i < args.length; i++) {
      String arg = args[i];
      switch (arg) {
        case "-h":
        case "--help":
          arguments.help = true;
          return arguments;
        case OP_DUPLICATE_MCID:
          arguments.operation = OP_DUPLICATE_MCID;
          break;
        case "-i":
        case "--input":
          arguments.input = value(args, ++i, arg);
          break;
        case "-d":
        case "--directory":
          arguments.directory = value(args, ++i, arg);
          break;
        case "--password":
          arguments.password = value(args, ++i, arg);
          break;
        default:
          throw argumentError("Unexpected argument " + arg);
      }
    }

    if (arguments.operation.isEmpty()) {
      throw argumentError("Missing operation " + OP_DUPLICATE_MCID + ".");
    }
    if (arguments.input.isEmpty() == arguments.directory.isEmpty()) {
      throw argumentError("Give exactly one of -i <file> and -d <directory>.");
    }
    return arguments;
  }

  /**
   * Check the input before processing.
   *
   * @param arguments parsed arguments
   * @throws ExpectedException ARG_INPUT_NOT_PDF or ARG_FOLDER_NOT_EXISTS
   */
  public static void check(Arguments arguments) throws ExpectedException {
    if (!arguments.input.isEmpty() && !isPdfFile(new File(arguments.input))) {
      throw new ExpectedException(
          ExitCodes.ARG_INPUT_NOT_PDF, ExitCodes.ARG_INPUT_NOT_PDF_MESSAGE + " " + arguments.input);
    }
    if (!arguments.directory.isEmpty() && !new File(arguments.directory).isDirectory()) {
      throw new ExpectedException(
          ExitCodes.ARG_FOLDER_NOT_EXISTS, ExitCodes.ARG_FOLDER_NOT_EXISTS_MESSAGE + " " + arguments.directory);
    }
  }

  /** Existing file with the .pdf extension (any case). */
  public static boolean isPdfFile(File file) {
    return file.isFile() && file.getName().toLowerCase(Locale.ROOT).endsWith(".pdf");
  }

  private static String value(String[] args, int index, String option) throws ExpectedException {
    if (index >= args.length || args[index].isEmpty()) {
      throw argumentError("Missing value of " + option + ".");
    }
    return args[index];
  }

  private static ExpectedException argumentError(String detail) {
    return new ExpectedException(ExitCodes.ARG_GENERAL, ExitCodes.ARG_GENERAL_MESSAGE + " " + detail);
  }
}

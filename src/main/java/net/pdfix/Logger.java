package net.pdfix;

import java.io.PrintStream;

import net.pdfix.pdfixlib.Pdfix;

/**
 * Log lines like the other PDFix actions ("[INFO] message", colored level) on standard error.
 * Standard output stays free for the report.
 *
 * The progress bar prints to the same stream without a line end, so all output goes through
 * this class: a log line first ends an open progress line.
 */
public final class Logger {
  private static final String RESET = "\033[0m";

  private static PrintStream out = System.err;
  private static boolean lineOpen = false;

  private Logger() {}

  /** Log levels with their console colors. */
  public enum Level {
    DEBUG("\033[36m"),
    INFO("\033[32m"),
    WARNING("\033[33m"),
    ERROR("\033[31m");

    private final String color;

    Level(String color) {
      this.color = color;
    }
  }

  /** Redirect the log, used by tests. */
  public static synchronized void setStream(PrintStream stream) {
    out = stream;
    lineOpen = false;
  }

  public static void info(String message) {
    log(Level.INFO, message);
  }

  public static void warning(String message) {
    log(Level.WARNING, message);
  }

  public static void error(String message) {
    log(Level.ERROR, message);
  }

  /** Latest PDFix SDK error as one line, for example "PDFix SDK error 30: Invalid PDF document.". */
  public static String formatSdkError(Pdfix pdfix) {
    return String.format("PDFix SDK error %d: %s", pdfix.GetErrorType(), pdfix.GetError());
  }

  /** Log an unexpected exception with its stack trace. */
  public static synchronized void exception(Throwable throwable) {
    log(Level.ERROR, throwable.toString());
    for (StackTraceElement element : throwable.getStackTrace()) {
      out.println("    at " + element);
    }
    out.flush();
  }

  public static synchronized void log(Level level, String message) {
    endOpenLine();
    out.println("[" + level.color + level.name() + RESET + "] " + message);
    out.flush();
  }

  /**
   * Print one state of the progress bar. Every state overwrites the previous one ("\r"); the last
   * one ends the line.
   */
  static synchronized void progress(String line, boolean last) {
    out.print((lineOpen ? "\r" : "") + line + (last ? "\n" : ""));
    out.flush();
    lineOpen = !last;
  }

  private static void endOpenLine() {
    if (lineOpen) {
      out.println();
      lineOpen = false;
    }
  }
}

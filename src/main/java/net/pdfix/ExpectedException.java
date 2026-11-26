package net.pdfix;

import net.pdfix.pdfixlib.Pdfix;

/**
 * Error with an exit code and a message for the user. The PDFix SDK error, if any, is logged on its
 * own line after the message.
 */
public class ExpectedException extends Exception {
  private static final long serialVersionUID = 1L;

  private final int exitCode;
  private final String sdkError;

  public ExpectedException(int exitCode, String message) {
    this(exitCode, message, "");
  }

  public ExpectedException(int exitCode, String message, Pdfix pdfix) {
    this(exitCode, message, Logger.formatSdkError(pdfix));
  }

  private ExpectedException(int exitCode, String message, String sdkError) {
    super(message);
    this.exitCode = exitCode;
    this.sdkError = sdkError;
  }

  public int getExitCode() {
    return exitCode;
  }

  public String getSdkError() {
    return sdkError;
  }

  /** Log the message and the PDFix SDK error line. */
  public void log() {
    Logger.error(getMessage());
    if (!sdkError.isEmpty()) {
      Logger.error(sdkError);
    }
  }
}

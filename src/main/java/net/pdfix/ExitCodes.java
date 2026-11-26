package net.pdfix;

/**
 * Defines all system exit codes for the application.
 *
 * Exit codes 0-100 are the number of duplicate MCIDs (successful run). Errors are above 100 and use the
 * ranges of the other PDFix actions shifted by 100: 12X PDFix SDK, 14X arguments.
 */
public class ExitCodes {
    /** Biggest code for successful execution. Exit code 0-100 represents number of duplicate MCIDs. */
    public static final int MAX_SUCCESS = 100;

    /** Uncaught General error. Out of 0-100 range. */
    public static final int GENERAL_ERROR = 101;

    /** PDFix SDK cannot open the PDF document. */
    public static final int PDFIX_FAILED_TO_OPEN = 120;

    /** PDF document needs a password to open. */
    public static final int PDFIX_PASSWORD = 121;

    /** Wrong command line arguments. */
    public static final int ARG_GENERAL = 140;

    /** Input file is not an existing PDF file. */
    public static final int ARG_INPUT_NOT_PDF = 141;

    /** Input folder does not exist. */
    public static final int ARG_FOLDER_NOT_EXISTS = 142;

    /** General error message for console. */
    public static final String GENERAL_MESSAGE = "Unforeseen error happened. More info in logs.";

    public static final String PDFIX_FAILED_TO_OPEN_MESSAGE = "Failed to open PDF document.";

    public static final String PDFIX_PASSWORD_MESSAGE =
        "PDF document is password-protected (pass the correct password with --password).";

    public static final String ARG_GENERAL_MESSAGE = "Failed to parse arguments. Please check the usage and try again.";

    public static final String ARG_INPUT_NOT_PDF_MESSAGE = "Input file must be an existing PDF document.";

    public static final String ARG_FOLDER_NOT_EXISTS_MESSAGE = "Input folder does not exist.";
}

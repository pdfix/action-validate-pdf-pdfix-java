package net.pdfix;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

public class LoggerTest {
  @AfterEach
  void resetStream() {
    Logger.setStream(System.err);
  }

  private static String capture(Runnable output) {
    ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    Logger.setStream(new PrintStream(bytes, true, StandardCharsets.UTF_8));
    output.run();
    return TestFiles.stripColors(bytes.toString(StandardCharsets.UTF_8));
  }

  @Test
  void levelsLikeOtherActions() {
    String log = capture(() -> {
      Logger.info("a");
      Logger.warning("b");
      Logger.error("c");
    });
    String nl = System.lineSeparator();
    assertEquals("[INFO] a" + nl + "[WARNING] b" + nl + "[ERROR] c" + nl, log);
  }

  @Test
  void logLineEndsOpenProgressLine() {
    String nl = System.lineSeparator();
    String log = capture(() -> {
      Logger.progress("P : 10%", false);
      Logger.progress("P : 20%", false);
      Logger.info("x");
      Logger.progress("P : 100%", true);
    });
    assertEquals("P : 10%\rP : 20%" + nl + "[INFO] x" + nl + "P : 100%\n", log);
  }

  @Test
  void expectedExceptionLogsSdkErrorAfterMessage() {
    String log = capture(() -> new ExpectedException(120, "Failed.").log());
    assertEquals("[ERROR] Failed." + System.lineSeparator(), log);
  }
}

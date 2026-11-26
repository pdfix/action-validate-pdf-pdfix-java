package net.pdfix;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

public class ConfigTest {
  private static String config() throws IOException {
    return new String(Files.readAllBytes(Paths.get(System.getProperty("user.dir"), "config.json")), StandardCharsets.UTF_8);
  }

  /** Error codes and messages from ExitCodes: XYZ with XYZ_MESSAGE (GENERAL_ERROR with GENERAL_MESSAGE). */
  private static Map<String, String> codeErrors() throws IllegalAccessException {
    Map<String, String> errors = new TreeMap<>();
    for (Field field : ExitCodes.class.getFields()) {
      if (field.getType() != int.class || !Modifier.isStatic(field.getModifiers()) || field.getName().equals("MAX_SUCCESS")) {
        continue;
      }
      String messageName = field.getName().equals("GENERAL_ERROR") ? "GENERAL_MESSAGE" : field.getName() + "_MESSAGE";
      try {
        errors.put(String.valueOf(field.getInt(null)), (String) ExitCodes.class.getField(messageName).get(null));
      } catch (NoSuchFieldException e) {
        throw new AssertionError("Missing " + messageName);
      }
    }
    return errors;
  }

  @Test
  void configListsAllErrors() throws Exception {
    String config = config();
    String block = config.substring(config.indexOf("\"errors\""), config.indexOf("}", config.indexOf("\"errors\"")));
    Map<String, String> configErrors = new TreeMap<>();
    Matcher matcher = Pattern.compile("\"(\\d+)\": \"([^\"]*)\"").matcher(block);
    while (matcher.find()) {
      configErrors.put(matcher.group(1), matcher.group(2));
    }
    assertEquals(codeErrors(), configErrors);
  }

  @Test
  void returnCodesAreDuplicateCounts() throws Exception {
    String config = config();
    String block = config.substring(config.indexOf("\"returnCodes\""), config.indexOf("]", config.indexOf("\"returnCodes\"")));
    StringBuilder expected = new StringBuilder();
    for (int i = 0; i <= ExitCodes.MAX_SUCCESS; i++) {
      expected.append(i).append(',');
    }
    assertEquals(expected.toString(), block.replaceAll("[^0-9,]", "").replaceFirst("^,", "") + ",");
    assertFalse(config.contains("\"configurations\""));
  }
}

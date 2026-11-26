package net.pdfix;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class ArgumentParserTest {
  @TempDir
  Path folder;

  private static int parseError(String... args) {
    return assertThrows(ExpectedException.class, () -> ArgumentParser.parse(args)).getExitCode();
  }

  @Test
  void parsesInputDirectoryAndPassword() throws Exception {
    ArgumentParser.Arguments arguments =
        ArgumentParser.parse(new String[] {"duplicate-mcid", "-i", "a.pdf", "--password", "a b"});
    assertEquals(ArgumentParser.OP_DUPLICATE_MCID, arguments.operation);
    assertEquals("a.pdf", arguments.input);
    assertEquals("", arguments.directory);
    assertEquals("a b", arguments.password);

    arguments = ArgumentParser.parse(new String[] {"--directory", "folder", "duplicate-mcid"});
    assertEquals("folder", arguments.directory);
    assertEquals("", arguments.password);
  }

  @Test
  void helpWins() throws Exception {
    assertTrue(ArgumentParser.parse(new String[] {"--help"}).help);
    assertTrue(ArgumentParser.parse(new String[] {"duplicate-mcid", "-h", "-x"}).help);
  }

  @Test
  void wrongArgumentsAreArgumentErrors() {
    assertEquals(ExitCodes.ARG_GENERAL, parseError());
    assertEquals(ExitCodes.ARG_GENERAL, parseError("-i", "a.pdf"));
    assertEquals(ExitCodes.ARG_GENERAL, parseError("duplicate-mcid"));
    assertEquals(ExitCodes.ARG_GENERAL, parseError("duplicate-mcid", "-i"));
    assertEquals(ExitCodes.ARG_GENERAL, parseError("duplicate-mcid", "-i", ""));
    assertEquals(ExitCodes.ARG_GENERAL, parseError("duplicate-mcid", "--password"));
    assertEquals(ExitCodes.ARG_GENERAL, parseError("duplicate-mcid", "-x"));
    assertEquals(ExitCodes.ARG_GENERAL, parseError("duplicate-mcid", "-i", "a.pdf", "-d", "folder"));
  }

  @Test
  void checksInputFile() throws IOException {
    ArgumentParser.Arguments arguments = new ArgumentParser.Arguments();
    arguments.input = folder.resolve("missing.pdf").toString();
    ExpectedException e = assertThrows(ExpectedException.class, () -> ArgumentParser.check(arguments));
    assertEquals(ExitCodes.ARG_INPUT_NOT_PDF, e.getExitCode());
    assertTrue(e.getMessage().endsWith(arguments.input));

    arguments.input = Files.writeString(folder.resolve("notes.txt"), "x").toString();
    assertEquals(ExitCodes.ARG_INPUT_NOT_PDF,
        assertThrows(ExpectedException.class, () -> ArgumentParser.check(arguments)).getExitCode());
  }

  @Test
  void checksDirectory() throws Exception {
    ArgumentParser.Arguments arguments = new ArgumentParser.Arguments();
    arguments.directory = folder.resolve("missing").toString();
    assertEquals(ExitCodes.ARG_FOLDER_NOT_EXISTS,
        assertThrows(ExpectedException.class, () -> ArgumentParser.check(arguments)).getExitCode());
    arguments.directory = folder.toString();
    ArgumentParser.check(arguments);
  }

  @Test
  void pdfExtensionInAnyCase() throws IOException {
    assertTrue(ArgumentParser.isPdfFile(Files.writeString(folder.resolve("A.PDF"), "x").toFile()));
    assertFalse(ArgumentParser.isPdfFile(Files.writeString(folder.resolve("a.pdf.txt"), "x").toFile()));
    assertFalse(ArgumentParser.isPdfFile(new File(folder.toFile(), "missing.pdf")));
  }
}

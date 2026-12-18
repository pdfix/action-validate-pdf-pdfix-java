# Duplicate MCID Validator using PDFix

A Java CLI tool that finds duplicate MCIDs (Marked Content Identifiers) in the page content of tagged PDF documents.

> [!WARNING]
> **Deprecated.** PDFix SDK has this check built in since version **10.1.0**, so this action is no longer
> developed and no new version will be released (the last one is `v1.0.0`). PDFix Desktop **4.1.0** and newer
> does not offer it for installation.
>
> Use instead:
>
> - **PDFix Desktop 4.1.0 and newer**: the built-in PDFix validation finds duplicate MCIDs, the action
>   **Fix Structure** repairs them.
> - **PDFix SDK 10.1.0 and newer**: `PdfDoc.SaveValidationReport` with the rule `tags.content.mcid_unique` writes
>   an XML report, the action `fix_tag_tree` repairs the document.
>
> The repository stays available for users of older PDFix Desktop versions and as an example of a Java action.

## Introduction

In a tagged PDF every piece of tagged page content has an MCID that the structure tree (tags) points to. An MCID must be unique on its page; when two pieces of content share one MCID, assistive technology cannot tell which tag they belong to. This tool reports every duplicate MCID with its page, position and text. It also warns about artifacts that have an MCID. It only reads the PDF and uses PDFix SDK without a license.

## Table of Contents

- [Duplicate MCID Validator using PDFix](#duplicate-mcid-validator-using-pdfix)
  - [Introduction](#introduction)
  - [Getting started](#getting-started)
  - [Usage](#usage)
  - [Commands](#commands)
  - [Arguments](#arguments)
  - [Report](#report)
  - [How it works](#how-it-works)
  - [Exit codes](#exit-codes)
  - [Examples](#examples)
  - [PDFix Desktop integration](#pdfix-desktop-integration)
  - [Build](#build)
  - [Help & support](#help--support)
  - [Licenses](#licenses)

## Getting started

You need **Java 11 or newer** installed (the project is compiled for Java 11). Java is not part of the release; install it yourself (also for PDFix Desktop).

## Usage

```bash
java -jar net.pdfix.validate-pdf-{version}.jar <command> [options]
```

## Commands

- `duplicate-mcid`: Check for and report duplicate MCID entries in a tagged PDF.

## Arguments

Give exactly one of `--input` and `--directory`.

| Option | Required | Type / expected value | Description |
|---|:---:|---|---|
| `-i`, `--input` | one of | Path to an existing `.pdf` file | PDF file to validate |
| `-d`, `--directory` | one of | Path to an existing directory | All `.pdf` files in the directory and its subdirectories |
| `--password` | no | String | Password to open encrypted PDF documents |
| `-h`, `--help` | no | Flag | Show usage |

## Report

The report goes to standard output; log lines (`[INFO]`, `[WARNING]`, `[ERROR]`) and the progress go to standard error. For every file:

```text
===============================================================================
File: input.pdf
Error: Duplicate MCID found
  MCID      : 0
  Page      : 1
  Index     : 2
  Type      : text
  BBox      : [178.32, 733.28, 418.06, 748.27]
  Content   : Multi-Platform PDF Library SDK

Total 1 duplicate MCID(s) found
===============================================================================
```

- `Error: Duplicate MCID found`: content with an MCID that was already used on the page (counted).
- `Warning: Artifact with MCID found`: an artifact has an MCID; it may still be used in the tag tree (not counted).
- The last line is `Total N duplicate MCID(s) found` or `No duplicate MCIDs found`.

## How it works

- Each PDF is opened with PDFix SDK (no license needed, the PDF is only read) and the content objects of every page are walked (page content only, not forms or annotations). An MCID that was already used on the same page is a duplicate; an artifact with an MCID is a warning.
- With `--directory` all `.pdf` files of the folder and its subfolders are checked in path order; a file that cannot be opened is reported in the log and the others are still checked.
- The report goes to stdout; log lines and progress go to stderr.
- **Checks before processing:** arguments (110), input file (111) or folder (112).

## Exit codes

| Code | Meaning |
|---|---|
| 0 | No duplicate MCIDs found |
| 1–100 | Number of duplicate MCIDs found (capped at 100; with `--directory` the sum over all files) |
| 101 | Unexpected error (`Failed to run the program.`), see the log |
| 110 | Invalid arguments |
| 111 | Input file is not an existing `.pdf` file |
| 112 | Input directory does not exist |
| 120 | Failed to open the PDF document (not a PDF or damaged) |
| 121 | The PDF document is password-protected (remove the password, or pass it with `--password`) |

With `--directory` a file that cannot be opened is reported in the log, the other files are still checked, and the code of the first error is returned.

## Examples

Report duplicate MCIDs in one PDF:

```bash
java -jar target/net.pdfix.validate-pdf-{version}.jar duplicate-mcid -i "path/to/your/file.pdf"
```

Report duplicate MCIDs in all PDFs of a folder and save the report:

```bash
java -jar target/net.pdfix.validate-pdf-{version}.jar duplicate-mcid -d "path/to/folder" > report.txt
```

Report duplicate MCIDs in an encrypted PDF:

```bash
java -jar target/net.pdfix.validate-pdf-{version}.jar duplicate-mcid -i "path/to/your/file.pdf" --password "<password>"
```

## PDFix Desktop integration

PDFix Desktop supports the integration of external actions into its user interface. The action **Duplicate MCID Report in TXT** runs the jar with `java -jar` and saves the report as a TXT file, so Java must be installed.

- Releases: `https://github.com/pdfix/action-validate-pdf-pdfix-java/releases/latest`

## Build

This project uses PDFix SDK for Java.

Download and install the PDFix SDK dependency into your local Maven repository:

```bash
mkdir -p lib
curl -L https://github.com/pdfix/pdfix_sdk_builds/releases/download/v10.0.0/java-net.pdfix.pdfixlib-10.0.0_14ecb689.jar.zip -o lib/pdfixlib-10.0.0.jar.zip
unzip lib/pdfixlib-10.0.0.jar.zip -d lib/
mvn install:install-file -Dfile=lib/net.pdfix.pdfixlib-10.0.0.jar -DgroupId=net.pdfix -DartifactId=net.pdfix.pdfixlib -Dversion=10.0.0 -Dpackaging=jar
```

Compile, test, and package (unit tests run with `mvn test` and `mvn package`):

```bash
mvn compile
mvn test
mvn package
```

## Help & support

If you have any questions or need assistance, contact `support@pdfix.net`.

## Licenses

- [PDFix Terms](https://pdfix.net/terms)

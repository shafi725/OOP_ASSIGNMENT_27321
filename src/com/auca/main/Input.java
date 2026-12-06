package com.auca.main;

import java.util.Scanner;

/** The ONE shared Scanner of the whole application. Only nextLine() is used. */
public final class Input {
    private static final Scanner SCANNER = new Scanner(System.in);

    private Input() {
    }

    /** Prints the prompt and returns the trimmed line typed by the user. */
    public static String ask(String prompt) {
        System.out.print(prompt);
        System.out.flush();
        if (!SCANNER.hasNextLine()) {
            System.out.println();
            System.out.println("  End of input reached - exiting.");
            System.exit(0);
        }
        String line = SCANNER.nextLine();
        return line == null ? "" : line.trim();
    }
}

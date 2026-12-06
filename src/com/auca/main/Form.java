package com.auca.main;

import com.auca.exceptions.PrerequisiteMissingException;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Generic four-step smart form used by every concrete entity:
 * (1) identification / prerequisite, (2) entity details, (3) validation / calculations,
 * (4) review / save.  BACK returns to the prior step, CANCEL discards unsaved work,
 * any field can be edited by its number without losing the other valid fields.
 * Nothing is written to the arrays until SAVE succeeds, so a cancelled form changes nothing.
 */
abstract class Form {
    private static final int OK = 0;
    private static final int NEXT = 1;
    private static final int BACK = 2;
    private static final int CANCEL = 3;
    private static final int KEEP = 4;
    private static final int DONE = 5;

    protected final String title;
    private final String[] stepTitle;
    protected final int n;
    protected final String[] label;
    protected final String[] type;
    protected final String[] hint;
    protected final int[] step;
    protected final boolean[] locked;
    protected final String[] val;
    /** Key (TIN, code, ID...) of the record saved by this form, used by prerequisite chaining. */
    protected String savedKey;
    private boolean quiet;

    /** spec rows: {label, javaType, hint, stepNumber(1-3)}. */
    protected Form(String title, String[] stepTitles, String[][] spec) {
        this.title = title;
        this.stepTitle = new String[]{"", stepTitles[0], stepTitles[1], stepTitles[2]};
        this.n = spec.length;
        label = new String[n];
        type = new String[n];
        hint = new String[n];
        step = new int[n];
        locked = new boolean[n];
        val = new String[n];
        for (int i = 0; i < n; i++) {
            label[i] = spec[i][0];
            type[i] = spec[i][1];
            hint[i] = spec[i][2];
            step[i] = Integer.parseInt(spec[i][3]);
        }
    }

    // ------------------------------------------------------------------ hooks for the concrete forms
    /** Validates one raw input and returns the normalized text to keep. */
    protected abstract String normalize(int i, String raw) throws Exception;

    /** Step 3: cross-field validation and calculations. Use say(...) for information lines. */
    protected void calculate() throws Exception {
    }

    /** Final revalidation and persistence (or in-place update). */
    protected abstract void save() throws Exception;

    /** Checks before the form opens (capacity, eligibility). */
    protected void beforeStart() throws Exception {
    }

    /** Context lines shown when a step opens. */
    protected void onEnter(int s) {
    }

    /** Resume support: register the missing prerequisite; return the raw value to re-validate, or null. */
    protected String registerPrerequisite(int i) {
        return null;
    }

    protected void onCancel() {
    }

    // ------------------------------------------------------------------ small helpers for subclasses
    protected final void say(String text) {
        if (!quiet) {
            System.out.println("  " + text);
        }
    }

    protected final LocalDate date(int i) {
        return LocalDate.parse(val[i]);
    }

    protected final BigDecimal money(int i) {
        return new BigDecimal(val[i]);
    }

    protected final boolean bool(int i) {
        return "YES".equals(val[i]);
    }

    protected final boolean has(int i) {
        return val[i] != null;
    }

    protected final void lock(int... indexes) {
        for (int k = 0; k < indexes.length; k++) {
            locked[indexes[k]] = true;
        }
    }

    protected static String yn(boolean b) {
        return b ? "YES" : "NO";
    }

    protected static void warn(Exception e) {
        String m = e.getMessage();
        System.out.println("  [!] " + e.getClass().getSimpleName() + ": " + (m == null ? "unexpected problem with the supplied data" : m));
    }

    // ------------------------------------------------------------------ engine
    /** Runs the form. Returns true when a record was saved, false when cancelled / refused. */
    public final boolean run() {
        try {
            beforeStart();
        } catch (Exception e) {
            warn(e);
            return false;
        }
        int s = firstStep();
        while (true) {
            int r = (s == 4) ? reviewStep() : entryStep(s);
            if (r == DONE) {
                return true;
            }
            if (r == CANCEL) {
                System.out.println();
                System.out.println("  Operation cancelled - unsaved work discarded; no record, balance or status was changed.");
                onCancel();
                return false;
            }
            if (r == NEXT) {
                s = nextStep(s);
            } else if (r == BACK) {
                int p = prevStep(s);
                if (p == s) {
                    System.out.println("  You are already at the first step.");
                }
                s = p;
            }
        }
    }

    private boolean hasEditable(int s) {
        for (int i = 0; i < n; i++) {
            if (step[i] == s && !locked[i]) return true;
        }
        return false;
    }

    private int firstStep() {
        int s = 1;
        while (s <= 2 && !hasEditable(s)) s++;
        return s;
    }

    private int nextStep(int s) {
        int t = s + 1;
        while (t <= 2 && !hasEditable(t)) t++;
        return t;
    }

    private int prevStep(int s) {
        int t = s - 1;
        while (t >= 1 && t <= 2 && !hasEditable(t)) t--;
        return t < 1 ? s : t;
    }

    private int nextUnset(int s) {
        for (int i = 0; i < n; i++) {
            if (step[i] == s && val[i] == null && !locked[i]) return i;
        }
        return -1;
    }

    private int prevEditable(int s, int from) {
        for (int j = from - 1; j >= 0; j--) {
            if (step[j] == s && !locked[j]) return j;
        }
        return -1;
    }

    private int entryStep(int s) {
        onEnter(s);
        while (true) {
            int i;
            while ((i = nextUnset(s)) >= 0) {
                int r = ask(i, false);
                if (r == CANCEL) return CANCEL;
                if (r == BACK) {
                    int p = prevEditable(s, i);
                    if (p < 0) return BACK;
                    if (ask(p, true) == CANCEL) return CANCEL;
                }
            }
            boolean ok = true;
            if (s == 3) {
                System.out.println();
                System.out.println("  --- Validation and calculations ---");
                ok = runCalc(false);
            }
            showBox(s);
            String cmd = Input.ask(ok
                    ? "  NEXT / BACK / CANCEL, or a field number to edit : "
                    : "  BACK / CANCEL, or a field number to fix (resolve the problem above) : ");
            if (cmd.equalsIgnoreCase("CANCEL")) return CANCEL;
            if (cmd.equalsIgnoreCase("BACK")) return BACK;
            if (cmd.equalsIgnoreCase("NEXT")) {
                if (ok) return NEXT;
                System.out.println("  Cannot continue: fix the problem reported above first.");
                continue;
            }
            int num = fieldNumber(cmd);
            if (num < 0) {
                System.out.println("  Unknown command '" + cmd + "'. Type NEXT, BACK, CANCEL or a field number (1-" + n + ").");
                continue;
            }
            editField(num);
        }
    }

    private int reviewStep() {
        while (true) {
            boolean ok = runCalc(true);
            showReview();
            String c = Input.ask("  [1] SAVE   [2] EDIT FIELD   [0] CANCEL   (or BACK / a field number) : ");
            if (c.equals("1") || c.equalsIgnoreCase("SAVE")) {
                if (!ok) {
                    System.out.println("  Cannot save: resolve the problems listed above (EDIT FIELD or BACK).");
                    continue;
                }
                try {
                    save();
                    System.out.println("  [OK] Saved successfully.");
                    return DONE;
                } catch (Exception e) {
                    warn(e);
                    System.out.println("  Nothing was saved. Fix the problem (EDIT FIELD / BACK) or CANCEL.");
                }
            } else if (c.equals("2") || c.equalsIgnoreCase("EDIT")) {
                String num = Input.ask("  Field number to edit : ");
                int k = fieldNumber(num);
                if (k < 0) {
                    System.out.println("  '" + num + "' is not a valid field number (1-" + n + ").");
                } else {
                    editField(k);
                }
            } else if (c.equals("0") || c.equalsIgnoreCase("CANCEL")) {
                return CANCEL;
            } else if (c.equalsIgnoreCase("BACK")) {
                return BACK;
            } else {
                int k = fieldNumber(c);
                if (k < 0) {
                    System.out.println("  Unknown choice '" + c + "'.");
                } else {
                    editField(k);
                }
            }
        }
    }

    private boolean runCalc(boolean silent) {
        quiet = silent;
        try {
            calculate();
            if (!silent) {
                System.out.println("  [OK] All checks passed.");
            }
            return true;
        } catch (Exception e) {
            warn(e);
            return false;
        } finally {
            quiet = false;
        }
    }

    /** Parses a field number; returns the 1-based number, or -1 when it is not numeric. */
    private int fieldNumber(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void editField(int num) {
        if (num < 1 || num > n) {
            System.out.println("  There is no field number " + num + " (valid: 1-" + n + ").");
            return;
        }
        int i = num - 1;
        if (locked[i]) {
            System.out.println("  Field " + two(num) + " (" + label[i] + ") is read-only (computed or locked).");
            return;
        }
        ask(i, true);
    }

    /** Asks one field until it is valid (re-prompts only this field). */
    private int ask(int i, boolean edit) {
        String preset = null;
        while (true) {
            String raw;
            if (preset != null) {
                raw = preset;
                preset = null;
            } else {
                String shown = edit && val[i] != null ? "(current: " + val[i] + " - BACK keeps it) " : "";
                raw = Input.ask("  " + two(i + 1) + " " + pad(label[i]) + " [" + tag(i) + "] " + shown + ": ");
                if (edit && (raw.equalsIgnoreCase("BACK") || raw.equalsIgnoreCase("CANCEL"))) {
                    System.out.println("  Edit abandoned - value unchanged.");
                    return KEEP;
                }
                if (raw.equalsIgnoreCase("CANCEL")) return CANCEL;
                if (raw.equalsIgnoreCase("BACK")) return BACK;
            }
            try {
                val[i] = normalize(i, raw);
                return OK;
            } catch (PrerequisiteMissingException e) {
                warn(e);
                String c = Input.ask("  [1] Register prerequisite now   [0] Cancel and re-enter : ");
                if (c.equals("1")) {
                    String again = registerPrerequisite(i);
                    if (again != null) {
                        System.out.println("  Prerequisite saved - resuming this form with your entered values.");
                        preset = again;
                    } else {
                        System.out.println("  Prerequisite was not registered. Please re-enter the value.");
                    }
                }
            } catch (Exception e) {
                warn(e);
            }
        }
    }

    // ------------------------------------------------------------------ display
    private static String two(int k) {
        return k < 10 ? "0" + k : String.valueOf(k);
    }

    private static String pad(String s) {
        StringBuilder sb = new StringBuilder(s);
        while (sb.length() < 24) sb.append(' ');
        return sb.toString();
    }

    private String tag(int i) {
        return hint[i].isEmpty() ? type[i] : type[i] + ", " + hint[i];
    }

    private String line(int i) {
        return two(i + 1) + " " + pad(label[i]) + " [" + tag(i) + "] : "
                + (val[i] == null ? "(not set)" : val[i]) + (locked[i] ? "   *" : "");
    }

    private void showBox(int s) {
        System.out.println();
        System.out.println("+------------------ " + title + " ------------------+");
        System.out.println("| STEP " + s + " OF 4 - " + stepTitle[s]);
        boolean any = false;
        for (int i = 0; i < n; i++) {
            if (step[i] == s) {
                System.out.println("| " + line(i));
                any = true;
            }
        }
        if (!any) {
            System.out.println("| (no input needed in this step - results are shown above)");
        }
        System.out.println("| NEXT / BACK / CANCEL      (* = read-only: computed or locked)");
        System.out.println("+----------------------------------------------------------------+");
    }

    private void showReview() {
        System.out.println();
        System.out.println("+------------------ " + title + " ------------------+");
        System.out.println("| STEP 4 OF 4 - REVIEW ALL " + n + " FIELDS");
        int lastStep = 0;
        for (int i = 0; i < n; i++) {
            if (step[i] != lastStep) {
                lastStep = step[i];
                System.out.println("| -- " + stepTitle[lastStep] + " --");
            }
            System.out.println("| " + line(i));
        }
        System.out.println("| [1] SAVE   [2] EDIT FIELD   [0] CANCEL      (* = read-only)");
        System.out.println("+----------------------------------------------------------------+");
    }
}

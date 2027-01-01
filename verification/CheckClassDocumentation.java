/*
The MIT License

Copyright (c) 2016-2027 kong <congcoi123@gmail.com>

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE.
*/

import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.DoWhileLoopTree;
import com.sun.source.tree.EnhancedForLoopTree;
import com.sun.source.tree.ForLoopTree;
import com.sun.source.tree.IfTree;
import com.sun.source.tree.ImportTree;
import com.sun.source.tree.LiteralTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.PackageTree;
import com.sun.source.tree.StatementTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.VariableTree;
import com.sun.source.tree.WhileLoopTree;
import com.sun.source.util.DocTrees;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreePathScanner;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javax.lang.model.element.Modifier;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.ToolProvider;

/**
 * Checks the documented type and first-party license inventory directly from the Java AST.
 *
 * <p>The audit visits package-private JUnit fixtures and nested named types, not only exported
 * classes visible in the production API documentation.
 *
 * @since 1.1.0
 */
public final class CheckClassDocumentation {

    private static String normalizeLicense(String text) {
        return text.replaceAll("(?m)^\\s*\\* ?", "").replaceAll("\\s+", " ").strip();
    }
    private static final List<String> ROOTS = List.of("src", "benchmarks/src", "verification");

    /**
     * Timed fixture operations whose first argument is a wait bound followed by a time unit.
     */
    private static final Set<String> TIMED_FIXTURE_OPERATIONS = Set.of(
            "await", "awaitTermination", "get", "poll", "tryAcquire", "tryLock");

    /**
     * Millisecond fixture operations whose first argument is a wait bound.
     */
    private static final Set<String> MILLIS_FIXTURE_OPERATIONS = Set.of(
            "Thread.sleep", "setSoTimeout", "setConnectTimeout", "setReadTimeout", "join");

    private CheckClassDocumentation() {
    }

    /**
     * Fails closed if a source root, first-party license, documented named type or explicit import
     * or a required control-flow block is missing. Prints bounded aggregate evidence rather than source contents.
     *
     * @param args no arguments; run from the repository root
     * @throws IOException if a source file cannot be inspected
     */
    public static void main(String[] args) throws IOException {
        if (args.length != 0) {
            throw new IllegalArgumentException("Run from the repository root without arguments");
        }
        List<Path> paths = new ArrayList<>();
        for (String root : ROOTS) {
            try (var files = Files.walk(Path.of(root))) {
                paths.addAll(files.filter(path -> !path.toString().contains(
                                File.separator + "target" + File.separator))
                        .filter(path -> path.toString().endsWith(".java"))
                        .filter(Files::isRegularFile).sorted().toList());
            }
        }

        var compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalStateException("A JDK is required");
        }
        var diagnostics = new DiagnosticCollector<JavaFileObject>();
        var inventory = new Inventory();
        String expectedLicense = normalizeLicense(Files.readString(Path.of("LICENSE"), StandardCharsets.UTF_8));
        try (var manager = compiler.getStandardFileManager(diagnostics, Locale.ROOT, StandardCharsets.UTF_8)) {
            var task = (JavacTask) compiler.getTask(null, manager, diagnostics,
                    List.of("-proc:none"), null, manager.getJavaFileObjectsFromPaths(paths));
            var docs = DocTrees.instance(task);
            for (CompilationUnitTree unit : task.parse()) {
                Path file = Path.of(unit.getSourceFile().toUri()).toAbsolutePath().normalize();
                String contents = Files.readString(file, StandardCharsets.UTF_8);
                Path relative = Path.of("").toAbsolutePath().normalize().relativize(file);
                int headerEnd = contents.indexOf("*/");
                if (!contents.startsWith("/*") || headerEnd < 2
                        || !expectedLicense.equals(normalizeLicense(contents.substring(2, headerEnd)))) {
                    inventory.errors.add(relative + ": missing or incomplete first-party MIT header");
                }
                if (unit.getTypeDecls().stream().filter(ClassTree.class::isInstance).count() != 1) {
                    inventory.errors.add(relative + ": expected one top-level type");
                }
                if (unit.getImports().stream().anyMatch(value -> value.getQualifiedIdentifier().toString()
                        .endsWith(".*"))) {
                    inventory.errors.add(relative + ": wildcard import");
                }
                boolean test = relative.toString().replace('\\', '/').matches("(?:.*/)?src/test/.*");
                new TreePathScanner<Void, Void>() {
                    @Override
                    public Void visitImport(ImportTree tree, Void unused) {
                        return null;
                    }

                    @Override
                    public Void visitPackage(PackageTree tree, Void unused) {
                        return null;
                    }

                    @Override
                    public Void visitMemberSelect(MemberSelectTree tree, Void unused) {
                        String qualified = tree.toString();
                        if (qualified.matches("(?!this\\.|super\\.)(?:[a-z][a-zA-Z0-9_]*\\.){2,}"
                                + "[A-Z][A-Za-z0-9_]*")) {
                            String name = qualified.substring(qualified.lastIndexOf('.') + 1);
                            boolean conflictingImport = unit.getImports().stream()
                                    .filter(value -> !value.isStatic())
                                    .map(value -> value.getQualifiedIdentifier().toString())
                                    .anyMatch(value -> value.endsWith("." + name)
                                            && !value.equals(qualified));
                            boolean conflictingType = unit.getTypeDecls().stream()
                                    .filter(ClassTree.class::isInstance)
                                    .map(ClassTree.class::cast)
                                    .anyMatch(value -> value.getSimpleName().contentEquals(name)
                                            && !qualified.equals(unit.getPackageName() + "." + name));
                            boolean scopedConflict = false;
                            for (var scope = getCurrentPath(); scope != null; scope = scope.getParentPath()) {
                                if (scope.getLeaf() instanceof ClassTree enclosing) {
                                    scopedConflict |= enclosing.getMembers().stream()
                                            .filter(ClassTree.class::isInstance)
                                            .map(ClassTree.class::cast)
                                            .anyMatch(value -> value.getSimpleName().contentEquals(name));
                                    scopedConflict |= enclosing.getTypeParameters().stream()
                                            .anyMatch(value -> value.getName().contentEquals(name));
                                } else if (scope.getLeaf() instanceof MethodTree method) {
                                    scopedConflict |= method.getTypeParameters().stream()
                                            .anyMatch(value -> value.getName().contentEquals(name));
                                }
                            }
                            if (conflictingImport || conflictingType || scopedConflict) {
                                inventory.qualifiedNameConflicts++;
                            } else {
                                long position = docs.getSourcePositions().getStartPosition(unit, tree);
                                inventory.errors.add(relative + ":" + unit.getLineMap().getLineNumber(position)
                                        + ": use an explicit import for " + qualified);
                            }
                        }
                        return super.visitMemberSelect(tree, unused);
                    }

                    private void requireBraces(StatementTree statement, boolean elseBranch) {
                        if (statement != null && statement.getKind() != Tree.Kind.BLOCK
                                && !(elseBranch && statement.getKind() == Tree.Kind.IF)) {
                            long position = docs.getSourcePositions().getStartPosition(unit, statement);
                            inventory.errors.add(relative + ":" + unit.getLineMap().getLineNumber(position)
                                    + ": unbraced control-flow body");
                        }
                    }

                    @Override
                    public Void visitIf(IfTree tree, Void unused) {
                        requireBraces(tree.getThenStatement(), false);
                        requireBraces(tree.getElseStatement(), true);
                        return super.visitIf(tree, unused);
                    }

                    @Override
                    public Void visitForLoop(ForLoopTree tree, Void unused) {
                        requireBraces(tree.getStatement(), false);
                        return super.visitForLoop(tree, unused);
                    }

                    @Override
                    public Void visitEnhancedForLoop(EnhancedForLoopTree tree, Void unused) {
                        requireBraces(tree.getStatement(), false);
                        return super.visitEnhancedForLoop(tree, unused);
                    }

                    @Override
                    public Void visitWhileLoop(WhileLoopTree tree, Void unused) {
                        requireBraces(tree.getStatement(), false);
                        return super.visitWhileLoop(tree, unused);
                    }

                    @Override
                    public Void visitDoWhileLoop(DoWhileLoopTree tree, Void unused) {
                        requireBraces(tree.getStatement(), false);
                        return super.visitDoWhileLoop(tree, unused);
                    }

                    @Override
                    public Void visitMethodInvocation(MethodInvocationTree tree, Void unused) {
                        String path = relative.toString().replace('\\', '/');
                        if ((path.startsWith("src/test/") || path.contains("/src/test/") ||
                                path.startsWith("benchmarks/src/"))
                                && !tree.getArguments().isEmpty()
                                && tree.getArguments().getFirst() instanceof LiteralTree literal
                                && literal.getValue() instanceof Number value && value.longValue() > 0) {
                            String method = tree.getMethodSelect().toString();
                            String simple = method.substring(method.lastIndexOf('.') + 1);
                            boolean timed = tree.getArguments().size() == 2
                                    && TIMED_FIXTURE_OPERATIONS.contains(simple)
                                    && tree.getArguments().get(1).toString().startsWith("TimeUnit.");
                            boolean milliseconds = tree.getArguments().size() == 1
                                    && (MILLIS_FIXTURE_OPERATIONS.contains(method)
                                            || MILLIS_FIXTURE_OPERATIONS.contains(simple));
                            if (timed || milliseconds) {
                                long position = docs.getSourcePositions().getStartPosition(unit, tree);
                                inventory.errors.add(relative + ":" + unit.getLineMap().getLineNumber(position)
                                        + ": name the fixture wait bound for " + method);
                            }
                        }
                        return super.visitMethodInvocation(tree, unused);
                    }

                    @Override
                    public Void visitVariable(VariableTree tree, Void unused) {
                        var parent = getCurrentPath().getParentPath();
                        if (parent.getLeaf() instanceof ClassTree owner
                                && tree.getInitializer() != null
                                && tree.getName().toString().matches("[A-Z][A-Z_0-9]*")
                                && tree.getType() != null
                                && tree.getType().toString().matches(
                                        "boolean|byte|short|int|long|float|double|char|String")
                                && (owner.getKind() == Tree.Kind.INTERFACE
                                        || (tree.getModifiers().getFlags().contains(Modifier.STATIC)
                                                && tree.getModifiers().getFlags().contains(Modifier.FINAL)))) {
                            inventory.documentedConstants++;
                            var doc = docs.getDocCommentTree(getCurrentPath());
                            if (doc == null || doc.getFullBody().isEmpty()) {
                                inventory.errors.add(relative + ": undocumented constant " + tree.getName());
                            }
                        }
                        return super.visitVariable(tree, unused);
                    }

                    @Override
                    public Void visitClass(ClassTree tree, Void unused) {
                        String name = tree.getSimpleName().toString();
                        if (!name.isEmpty()) {
                            inventory.types++;
                            if (test) {
                                inventory.testTypes++;
                                if (!tree.getModifiers().getFlags().contains(Modifier.PUBLIC)
                                        && !tree.getModifiers().getFlags().contains(Modifier.PROTECTED)
                                        && !tree.getModifiers().getFlags().contains(Modifier.PRIVATE)) {
                                    inventory.packagePrivateTestTypes++;
                                }
                            }
                            var doc = docs.getDocCommentTree(getCurrentPath());
                            if (doc == null || doc.getFullBody().isEmpty()) {
                                inventory.errors.add(relative + ": undocumented named type " + name);
                            }
                        }
                        return super.visitClass(tree, unused);
                    }
                }.scan(unit, null);
            }
        }
        if (diagnostics.getDiagnostics().stream().anyMatch(d -> d.getKind() == Diagnostic.Kind.ERROR)) {
            throw new IllegalStateException("Java source parsing failed during documentation audit");
        }
        if (!inventory.errors.isEmpty() || inventory.testTypes == 0 || inventory.packagePrivateTestTypes == 0) {
            inventory.errors.forEach(System.err::println);
            throw new IllegalStateException("Source documentation inventory failed");
        }
        System.out.printf(Locale.ROOT,
                "{\"status\":\"class-docs-verified\",\"files\":%d,\"namedTypes\":%d,"
                        + "\"testTypes\":%d,\"packagePrivateTestTypes\":%d,\"qualifiedNameConflicts\":%d,"
                        + "\"documentedConstants\":%d}%n",
                paths.size(), inventory.types, inventory.testTypes, inventory.packagePrivateTestTypes,
                inventory.qualifiedNameConflicts, inventory.documentedConstants);
    }

    /**
     * Counts named types and retains only relative, actionable source diagnostics.
     */
    private static final class Inventory {
        private int types;
        private int testTypes;
        private int packagePrivateTestTypes;
        private int qualifiedNameConflicts;
        private int documentedConstants;
        private final List<String> errors;

        /** Creates the collection for actionable source diagnostics. */
        private Inventory() {
            this.errors = new ArrayList<>();
        }
    }
}

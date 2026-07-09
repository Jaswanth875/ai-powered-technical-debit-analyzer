package com.techdebt.analyzer.service;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ComplexityCalculatorServiceTest {

    private final ComplexityCalculatorService service = new ComplexityCalculatorService();

    private MethodDeclaration parseFirstMethod(String classBody) {
        String source = "class T { " + classBody + " }";
        CompilationUnit cu = new JavaParser().parse(source).getResult().orElseThrow();
        return cu.findAll(MethodDeclaration.class).get(0);
    }

    @Test
    void straightLineMethodHasBaseComplexityOne() {
        MethodDeclaration method = parseFirstMethod("void m() { int x = 1; int y = 2; }");
        var result = service.analyze(method);
        assertEquals(1, result.cyclomaticComplexity);
        assertEquals(0, result.maxNestingDepth);
    }

    @Test
    void ifElseAddsOneToComplexity() {
        MethodDeclaration method = parseFirstMethod("void m(int x) { if (x > 0) { x++; } else { x--; } }");
        var result = service.analyze(method);
        assertEquals(2, result.cyclomaticComplexity);
        assertEquals(1, result.maxNestingDepth);
    }

    @Test
    void nestedIfsIncreaseNestingDepthAndComplexity() {
        MethodDeclaration method = parseFirstMethod(
                "void m(int x, int y) { if (x > 0) { if (y > 0) { if (x > y) { x = y; } } } }");
        var result = service.analyze(method);
        assertEquals(4, result.cyclomaticComplexity); // base 1 + 3 ifs
        assertEquals(3, result.maxNestingDepth);
    }

    @Test
    void logicalOperatorsAndTernaryEachAddComplexity() {
        MethodDeclaration method = parseFirstMethod(
                "int m(boolean a, boolean b) { int r = (a && b) ? 1 : 0; return r; }");
        var result = service.analyze(method);
        // base(1) + && (1) + ternary (1) = 3
        assertEquals(3, result.cyclomaticComplexity);
    }

    @Test
    void loopsAddComplexityAndNestingDepth() {
        MethodDeclaration method = parseFirstMethod(
                "void m(int[] arr) { for (int i = 0; i < arr.length; i++) { while (arr[i] > 0) { arr[i]--; } } }");
        var result = service.analyze(method);
        assertEquals(3, result.cyclomaticComplexity); // base 1 + for + while
        assertEquals(2, result.maxNestingDepth);
    }
}

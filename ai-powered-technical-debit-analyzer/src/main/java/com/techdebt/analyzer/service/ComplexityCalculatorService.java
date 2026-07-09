package com.techdebt.analyzer.service;

import com.github.javaparser.ast.expr.BinaryExpr;
import com.github.javaparser.ast.expr.ConditionalExpr;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.stmt.*;
import com.github.javaparser.ast.visitor.VoidVisitorAdapter;
import org.springframework.stereotype.Service;

/**
 * Computes McCabe cyclomatic complexity (decision points + 1) and the
 * maximum nesting depth for a single method body.
 *
 * Cyclomatic complexity counts: if, for, foreach, while, do-while, case
 * labels, catch blocks, ternary expressions and short-circuit
 * boolean operators (&&, ||).
 */
@Service
public class ComplexityCalculatorService {

    public ComplexityResult analyze(MethodDeclaration method) {
        ComplexityVisitor visitor = new ComplexityVisitor();
        method.accept(visitor, null);
        return new ComplexityResult(visitor.complexity, visitor.maxDepth);
    }

    public static class ComplexityResult {
        public final int cyclomaticComplexity;
        public final int maxNestingDepth;

        public ComplexityResult(int cyclomaticComplexity, int maxNestingDepth) {
            this.cyclomaticComplexity = cyclomaticComplexity;
            this.maxNestingDepth = maxNestingDepth;
        }
    }

    /**
     * Walks the AST once, tracking both the running decision-point count
     * (for cyclomatic complexity) and current block nesting depth.
     */
    private static class ComplexityVisitor extends VoidVisitorAdapter<Void> {
        int complexity = 1; // base path
        int currentDepth = 0;
        int maxDepth = 0;

        private void enterBlock() {
            currentDepth++;
            maxDepth = Math.max(maxDepth, currentDepth);
        }

        private void exitBlock() {
            currentDepth--;
        }

        @Override
        public void visit(IfStmt n, Void arg) {
            complexity++;
            enterBlock();
            super.visit(n, arg);
            exitBlock();
        }

        @Override
        public void visit(ForStmt n, Void arg) {
            complexity++;
            enterBlock();
            super.visit(n, arg);
            exitBlock();
        }

        @Override
        public void visit(ForEachStmt n, Void arg) {
            complexity++;
            enterBlock();
            super.visit(n, arg);
            exitBlock();
        }

        @Override
        public void visit(WhileStmt n, Void arg) {
            complexity++;
            enterBlock();
            super.visit(n, arg);
            exitBlock();
        }

        @Override
        public void visit(DoStmt n, Void arg) {
            complexity++;
            enterBlock();
            super.visit(n, arg);
            exitBlock();
        }

        @Override
        public void visit(SwitchEntry n, Void arg) {
            // Each non-default case label adds a decision point.
            if (!n.getLabels().isEmpty()) {
                complexity++;
            }
            enterBlock();
            super.visit(n, arg);
            exitBlock();
        }

        @Override
        public void visit(CatchClause n, Void arg) {
            complexity++;
            enterBlock();
            super.visit(n, arg);
            exitBlock();
        }

        @Override
        public void visit(ConditionalExpr n, Void arg) {
            complexity++; // ternary
            super.visit(n, arg);
        }

        @Override
        public void visit(BinaryExpr n, Void arg) {
            if (n.getOperator() == BinaryExpr.Operator.AND || n.getOperator() == BinaryExpr.Operator.OR) {
                complexity++;
            }
            super.visit(n, arg);
        }
    }
}

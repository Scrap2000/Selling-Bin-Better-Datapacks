package net.mcreator.sellingbinbetterdatapacks;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** A small arithmetic-only parser. No scripting engine or external dependencies. */
public final class MathEvaluator {
    private MathEvaluator() {}
    public static double evaluate(String expression, Map<String, Double> variables) {
        return finite(EXPRESSIONS.get(expression, MathEvaluator::compile).eval(variables), "Non-finite result");
    }
    @FunctionalInterface private interface Expr { double eval(Map<String,Double> vars); }
    static final BoundedCache<String,Expr> EXPRESSIONS = new BoundedCache<>(512);
    static final BoundedCache<String,ConditionPlan> CONDITIONS = new BoundedCache<>(512);
    private static Expr compile(String expression) {
        preflight(expression);
        Parser p = new Parser(expression);
        Expr result = p.sum();
        p.space();
        if (p.pos != expression.length()) throw p.error("Unexpected token");
        return result;
    }
    private static double finite(double v, String message) {
        if (!Double.isFinite(v)) throw new IllegalArgumentException(message);
        return v;
    }
    private record IfParts(List<String> args, int end) {}
    private static void preflight(String expression) {
        if (expression.length() > 4096) throw new IllegalArgumentException("Expression too long");
        int nesting = 0;
        for (int i = 0; i < expression.length(); i++) {
            char c = expression.charAt(i);
            if (c == '"' || c == '\'') { i = quotedEnd(expression, i); continue; }
            if (c == '(' && ++nesting > 64) throw new IllegalArgumentException("Expression nesting too deep");
            if (c == ')') nesting--;
        }
    }
    /** Syntax-only validation: no item values or arithmetic are evaluated. */
    public static void validate(String expression, boolean condition) {
        var vars = new ValidationVariables();
        if (condition) evaluateCondition(expression, vars); else evaluate(expression, vars);
    }
    private static final class ValidationVariables extends java.util.HashMap<String,Double> {}

    // Skip quoted literals when locating operators, parentheses, and commas.
    private static int quotedEnd(String text, int start) {
        char quote = text.charAt(start);
        for (int i = start + 1; i < text.length(); i++) {
            if (text.charAt(i) == '\\') { i++; continue; }
            if (text.charAt(i) == quote) return i;
        }
        throw new IllegalArgumentException("Unclosed string literal");
    }

    /** Boolean expressions with comparison, !, &&, || and grouping. */
    public static boolean evaluateCondition(String expression, Map<String, Double> variables) {
        if (expression.length() > 4096) throw new IllegalArgumentException("Condition too long");
        return condition(expression.trim(), variables, 0);
    }

    private record ConditionPlan(String op,String left,String right) {}
    private static boolean condition(String text, Map<String,Double> vars, int depth) {
        if (depth > 64 || text.isEmpty()) throw new IllegalArgumentException("Invalid condition nesting or empty condition");
        ConditionPlan plan = CONDITIONS.get(text, MathEvaluator::compileCondition);
        String op=plan.op();
        return switch (op) {
            case "||", "&&" -> {
                boolean left=condition(plan.left(),vars,depth+1);
                if (vars instanceof ValidationVariables) { condition(plan.right(),vars,depth+1); yield true; }
                yield op.equals("||") ? left || condition(plan.right(),vars,depth+1) : left && condition(plan.right(),vars,depth+1);
            }
            case "group" -> condition(plan.left(),vars,depth+1);
            case "!" -> !condition(plan.left(),vars,depth+1);
            case "true" -> true;
            case "false" -> false;
            case "number" -> evaluate(plan.left(),vars)!=0;
            default -> {
                double left=evaluate(plan.left(),vars), right=evaluate(plan.right(),vars);
                yield switch(op) {
                    case "<" -> left<right; case "<=" -> left<=right;
                    case ">" -> left>right; case ">=" -> left>=right;
                    case "==" -> left==right; case "!=" -> left!=right;
                    default -> throw new IllegalArgumentException("Unknown comparison");
                };
            }
        };
    }
    private static ConditionPlan compileCondition(String text) {
        int level = 0, or = -1, and = -1, firstClose = -1;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"' || c == '\'') { i = quotedEnd(text, i); continue; }
            if (c == '(') level++;
            else if (c == ')') {
                if (--level < 0) throw new IllegalArgumentException("Unbalanced condition");
                if (level == 0 && firstClose < 0) firstClose = i;
            } else if (level == 0 && i + 1 < text.length()) {
                if (or < 0 && text.startsWith("||", i)) or = i;
                if (and < 0 && text.startsWith("&&", i)) and = i;
            }
        }
        if (level != 0) throw new IllegalArgumentException("Unbalanced condition");
        int split = or >= 0 ? or : and;
        if (split >= 0) {
            String left=text.substring(0,split).trim(), right=text.substring(split+2).trim();
            if (left.isEmpty() || right.isEmpty()) throw new IllegalArgumentException("Missing logical operand");
            return new ConditionPlan(or>=0?"||":"&&",left,right);
        }
        if (text.startsWith("(") && firstClose==text.length()-1)
            return new ConditionPlan("group",text.substring(1,text.length()-1).trim(),null);
        if (text.startsWith("!") && !text.startsWith("!=")) return new ConditionPlan("!",text.substring(1).trim(),null);
        if (text.equals("true") || text.equals("false")) return new ConditionPlan(text,null,null);
        String op = null;
        int start = -1, end = -1;
        level = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"' || c == '\'') { i = quotedEnd(text, i); continue; }
            if (c == '(') level++;
            else if (c == ')') level--;
            else if (level == 0) {
                for (String candidate : List.of("<=", ">=", "==", "!=", "<", ">")) {
                    if (text.startsWith(candidate, i)) {
                        if (op != null) throw new IllegalArgumentException("Only one comparison is supported");
                        op = candidate; start = i; end = i + candidate.length();
                        i = end - 1; break;
                    }
                }
            }
        }
        return op==null ? new ConditionPlan("number",text,null) : new ConditionPlan(op,text.substring(0,start),text.substring(end));
    }

    private static IfParts splitIf(String text) {
        List<String> args = new ArrayList<>();
        int start=0, nesting=0;
        for (int pos=0; pos<text.length(); pos++) {
            char c=text.charAt(pos);
            if (c=='"' || c=='\'') { pos=quotedEnd(text,pos); continue; }
            if (c=='(') nesting++;
            else if (c==')') {
                if (nesting==0) {
                    args.add(text.substring(start,pos).trim());
                    if (args.size()!=3 || args.stream().anyMatch(String::isEmpty)) throw new IllegalArgumentException("if requires three arguments");
                    return new IfParts(List.copyOf(args),pos+1);
                }
                nesting--;
            } else if (c==',' && nesting==0) { args.add(text.substring(start,pos).trim()); start=pos+1; }
        }
        throw new IllegalArgumentException("Unclosed if expression");
    }

    private static final class Parser {
        private final String text;
        private int pos,depth;
        Parser(String text) { this.text=text; }
        void space() { while(pos<text.length() && Character.isWhitespace(text.charAt(pos))) pos++; }
        boolean take(char c) { space(); if(pos<text.length() && text.charAt(pos)==c) { pos++; return true; } return false; }
        void require(char c) { if(!take(c)) throw error("Expected '"+c+"'"); }
        IllegalArgumentException error(String msg) { return new IllegalArgumentException(msg+" at position "+pos); }
        Expr sum() { return chain(false); }
        Expr product() { return chain(true); }
        Expr chain(boolean product) {
            Expr first=product?unary():product();
            List<Character> ops=new ArrayList<>(); List<Expr> rest=new ArrayList<>();
            while(true) {
                space(); if(pos>=text.length()) break;
                char c=text.charAt(pos);
                if(!(product?c=='*'||c=='/'||c=='%':c=='+'||c=='-')) break;
                pos++; ops.add(c); rest.add(product?unary():product());
            }
            if(ops.isEmpty()) return first;
            var operators=List.copyOf(ops); var operands=List.copyOf(rest);
            return vars -> {
                double v=first.eval(vars);
                for(int i=0;i<operators.size();i++) {
                    double r=operands.get(i).eval(vars);
                    if(vars instanceof ValidationVariables) { v=1; continue; }
                    v=finite(switch(operators.get(i)) { case '+' -> v+r; case '-' -> v-r; case '*' -> v*r; case '/' -> v/r; case '%' -> v%r; default -> throw new AssertionError(); },"Non-finite arithmetic result");
                }
                return v;
            };
        }
        Expr unary() {
            if(++depth>64) throw error("Expression nesting too deep");
            try {
                if(take('+')) return unary();
                if(take('-')) { Expr child=unary(); return vars -> -child.eval(vars); }
                return power();
            } finally { depth--; }
        }
        Expr power() {
            Expr base=atom();
            if(!take('^')) return base;
            Expr exponent=unary();
            return vars -> { double a=base.eval(vars), b=exponent.eval(vars); return vars instanceof ValidationVariables?1:finite(Math.pow(a,b),"Non-finite power"); };
        }
        Expr atom() {
            space();
            if(take('(')) { Expr v=sum(); require(')'); return v; }
            if(pos>=text.length()) throw error("Expected number or variable");
            char c=text.charAt(pos);
            if(Character.isLetter(c)||c=='_') {
                int start=pos++;
                while(pos<text.length() && (Character.isLetterOrDigit(text.charAt(pos)) || text.charAt(pos)=='_')) pos++;
                String name=text.substring(start,pos);
                if(take('(')) {
                    if(name.equals("if")) return conditional();
                    if(ListFunctions.supports(name)) return listFunction(name);
                    List<Expr> args=new ArrayList<>();
                    if(!take(')')) { do { args.add(sum()); } while(take(',')); require(')'); }
                    validateArity(name,args.size());
                    var frozen=List.copyOf(args);
                    return vars -> {
                        List<Double> a=new ArrayList<>(frozen.size());
                        for(Expr expr:frozen) a.add(expr.eval(vars));
                        return vars instanceof ValidationVariables?1:finite(function(name,a),"Non-finite function result: "+name);
                    };
                }
                return vars -> {
                    if(vars instanceof ValidationVariables) return 1;
                    Double v=vars.get(name);
                    if(v==null) throw new IllegalArgumentException("Unavailable variable: "+name);
                    return finite(v,"Non-finite variable: "+name);
                };
            }
            int start = pos;
            while (pos < text.length() && Character.isDigit(text.charAt(pos))) pos++;
            if (pos < text.length() && text.charAt(pos) == '.') {
                pos++;
                while (pos < text.length() && Character.isDigit(text.charAt(pos))) pos++;
            }
            if (start == pos) throw error("Expected number or variable");
            if (pos < text.length() && (text.charAt(pos) == 'e' || text.charAt(pos) == 'E')) {
                pos++;
                if (pos < text.length() && (text.charAt(pos) == '+' || text.charAt(pos) == '-')) pos++;
                while (pos < text.length() && Character.isDigit(text.charAt(pos))) pos++;
            }
            double literal=Double.parseDouble(text.substring(start,pos));
            return vars -> vars instanceof ValidationVariables ? 1 : finite(literal,"Non-finite number");
        }
        Expr listFunction(String function) {
            space();
            int start = pos;
            while (pos < text.length() && (Character.isLetterOrDigit(text.charAt(pos)) || text.charAt(pos) == '_')) pos++;
            String input = text.substring(start, pos);
            if (!input.matches("[A-Za-z_][A-Za-z0-9_]*")) throw error("Expected list input name");
            Object expected = null; Expr expectedExpression=null;
            if (function.equals("count_matches")) {
                require(','); space();
                if (pos < text.length() && (text.charAt(pos) == '"' || text.charAt(pos) == '\'')) {
                    int end = quotedEnd(text, pos);
                    StringBuilder literal = new StringBuilder();
                    for (int i = pos+1; i < end; i++) {
                        char c = text.charAt(i);
                        if (c == '\\') {
                            c = text.charAt(++i);
                            c = switch (c) { case 'n' -> '\n'; case 'r' -> '\r'; case 't' -> '\t'; case '\\', '"', '\'' -> c; default -> throw error("Invalid string escape"); };
                        }
                        literal.append(c);
                    }
                    expected = literal.toString(); pos = end+1;
                } else {
                    int before = pos;
                    while (pos < text.length() && Character.isLetter(text.charAt(pos))) pos++;
                    String word = text.substring(before, pos);
                    space();
                    if ((word.equals("true") || word.equals("false")) && pos < text.length() && text.charAt(pos) == ')') expected = Boolean.valueOf(word);
                    else {
                        pos = before;
                        Expr number = sum();
                        String raw = text.substring(before, pos).trim();
                        // Preserve exact large integer/decimal literals when comparing NBT numbers.
                        try { expected = new java.math.BigDecimal(raw); expectedExpression=number; }
                        catch (NumberFormatException ignored) { expectedExpression = number; }
                    }
                }
            }
            require(')');
            Object constant=expected; Expr expr=expectedExpression;
            return vars -> {
                if (vars instanceof ValidationVariables) { if(expr!=null) expr.eval(vars); return 1; }
                double number=expr==null ? 0 : expr.eval(vars);
                Object target=constant!=null ? constant : expr!=null ? number : null;
                return finite(ListFunctions.evaluate(function,vars,input,target),"Non-finite list result");
            };
        }
        Expr conditional() {
            IfParts parts=splitIf(text.substring(pos)); pos+=parts.end();
            List<String> args=parts.args();
            return vars -> {
                boolean test=evaluateCondition(args.get(0),vars);
                if(vars instanceof ValidationVariables) { evaluate(args.get(1),vars); evaluate(args.get(2),vars); return 1; }
                return evaluate(args.get(test?1:2),vars);
            };
        }
    }
    private static void validateArity(String name,int size) {
            int arity = switch (name) {
                case "min", "max", "pow", "step", "hypot" -> 2;
                case "clamp", "lerp", "smoothstep", "between" -> 3;
                case "map" -> 5;
                case "abs", "sqrt", "round", "floor", "ceil", "sign", "trunc", "log", "log10", "exp" -> 1;
                case "sum", "avg" -> -1;
                default -> throw new IllegalArgumentException("Unknown function: " + name);
            };
            if (arity == -1 ? size == 0 : size != arity) throw new IllegalArgumentException(name + (arity == -1 ? " requires at least one argument" : " requires " + arity + " arguments"));
    }
    private static double function(String name, List<Double> a) {
            double x = a.get(0);
            return switch (name) {
                case "min" -> Math.min(x, a.get(1));
                case "max" -> Math.max(x, a.get(1));
                case "pow" -> Math.pow(x, a.get(1));
                case "clamp" -> {
                    if (a.get(1) > a.get(2)) throw new IllegalArgumentException("clamp minimum exceeds maximum");
                    yield Math.max(a.get(1), Math.min(a.get(2), x));
                }
                case "lerp" -> x + (a.get(1) - x) * a.get(2);
                case "map" -> {
                    double low = a.get(1), high = a.get(2);
                    if (low == high) throw new IllegalArgumentException("map input range has zero width");
                    yield a.get(3) + (a.get(4) - a.get(3)) * ((x - low) / (high - low));
                }
                case "smoothstep" -> {
                    double low = x, high = a.get(1);
                    if (high <= low) throw new IllegalArgumentException("smoothstep maximum must exceed minimum");
                    double t = Math.max(0, Math.min(1, (a.get(2) - low) / (high - low)));
                    yield t * t * (3 - 2 * t);
                }
                case "between" -> {
                    if (a.get(1) > a.get(2)) throw new IllegalArgumentException("between minimum exceeds maximum");
                    yield x >= a.get(1) && x <= a.get(2) ? 1 : 0;
                }
                case "step" -> a.get(1) >= x ? 1 : 0;
                case "hypot" -> Math.hypot(x, a.get(1));
                case "sign" -> Math.signum(x);
                case "trunc" -> x < 0 ? Math.ceil(x) : Math.floor(x);
                case "log" -> Math.log(x);
                case "log10" -> Math.log10(x);
                case "exp" -> Math.exp(x);
                case "sum" -> a.stream().mapToDouble(Double::doubleValue).sum();
                case "avg" -> a.stream().mapToDouble(Double::doubleValue).average().orElseThrow();
                case "abs" -> Math.abs(x);
                case "sqrt" -> Math.sqrt(x);
                case "round" -> (double) Math.round(x);
                case "floor" -> Math.floor(x);
                case "ceil" -> Math.ceil(x);
                default -> throw new IllegalArgumentException("Unknown function: " + name);
            };
        }
}

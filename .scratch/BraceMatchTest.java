package com.huidiandian.ai.service.lowcode.helper;

public class BraceMatchTest {

    // 原始简易括号匹配算法
    private static int findMatchingBraceStartSimpleOld(String text, int closeBraceIndex) {
        int depth = 0;
        for (int i = closeBraceIndex; i >= 0; i--) {
            char c = text.charAt(i);
            if (c == '}') {
                depth++;
            } else if (c == '{') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    // 重构后的高精度括号匹配算法
    private static int findMatchingBraceStartSimpleNew(String text, int closeBraceIndex) {
        if (text == null || closeBraceIndex < 0 || closeBraceIndex >= text.length()) {
            return -1;
        }
        if (text.charAt(closeBraceIndex) != '}') {
            return -1;
        }
        int[] stack = new int[closeBraceIndex + 1];
        int top = 0;

        boolean inSingle = false;
        boolean inDouble = false;
        boolean inTemplate = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;

        for (int i = 0; i <= closeBraceIndex; i++) {
            char c = text.charAt(i);
            char next = i + 1 < text.length() ? text.charAt(i + 1) : '\0';
            char prev = i > 0 ? text.charAt(i - 1) : '\0';
            if (inLineComment) {
                if (c == '\n' || c == '\r') {
                    inLineComment = false;
                }
                continue;
            }
            if (inBlockComment) {
                if (c == '*' && next == '/') {
                    inBlockComment = false;
                    i++;
                }
                continue;
            }
            if (!inSingle && !inDouble && !inTemplate) {
                if (c == '/' && next == '/') {
                    inLineComment = true;
                    i++;
                    continue;
                }
                if (c == '/' && next == '*') {
                    inBlockComment = true;
                    i++;
                    continue;
                }
            }
            if (prev == '\\' && (inSingle || inDouble)) {
                continue;
            }
            if (c == '\'' && !inDouble && !inTemplate) {
                inSingle = !inSingle;
                continue;
            }
            if (c == '"' && !inSingle && !inTemplate) {
                inDouble = !inDouble;
                continue;
            }
            if (c == '`' && !inSingle && !inDouble) {
                inTemplate = !inTemplate;
                continue;
            }
            if (inSingle || inDouble || inTemplate) {
                continue;
            }
            if (c == '{') {
                stack[top++] = i;
            } else if (c == '}') {
                if (top > 0) {
                    int openIdx = stack[--top];
                    if (i == closeBraceIndex) {
                        return openIdx;
                    }
                }
            }
        }
        return -1;
    }

    public static void main(String[] args) {
        System.out.println("====== 开始括号匹配算法测试 ======");

        // 测试用例 1：正常的 try catch
        String case1 = "try {\n  doSomething();\n} catch (e) {}";
        int closeIdx1 = case1.indexOf("} catch");
        int expected1 = case1.indexOf('{');
        runTest("用例 1 (正常)", case1, closeIdx1, expected1);

        // 测试用例 2：包含单行注释的括号
        String case2 = "try {\n  // }\n  doSomething();\n} catch (e) {}";
        int closeIdx2 = case2.indexOf("} catch");
        int expected2 = case2.indexOf('{');
        runTest("用例 2 (包含注释中的右括号)", case2, closeIdx2, expected2);

        // 测试用例 3：包含双引号字符串中的括号
        String case3 = "try {\n  let a = \"}\";\n} catch (e) {}";
        int closeIdx3 = case3.indexOf("} catch");
        int expected3 = case3.indexOf('{');
        runTest("用例 3 (包含双引号内的右括号)", case3, closeIdx3, expected3);

        // 测试用例 4：包含模板字面量中的括号
        String case4 = "try {\n  let a = `}`;\n} catch (e) {}";
        int closeIdx4 = case4.indexOf("} catch");
        int expected4 = case4.indexOf('{');
        runTest("用例 4 (包含模板字面量内的右括号)", case4, closeIdx4, expected4);

        // 测试用例 5：复杂的嵌套结构
        String case5 = "try {\n  if (true) {\n    while(false) {\n      let x = \"}\"; // }\n    }\n  }\n} catch (e) {}";
        int closeIdx5 = case5.indexOf("} catch");
        int expected5 = case5.indexOf('{');
        runTest("用例 5 (复杂的嵌套及注释字符串干扰)", case5, closeIdx5, expected5);

        System.out.println("====== 测试结束 ======");
    }

    private static void runTest(String name, String code, int closeIdx, int expectedOpenIdx) {
        System.out.println("--- 运行 " + name + " ---");
        int oldResult = findMatchingBraceStartSimpleOld(code, closeIdx);
        int newResult = findMatchingBraceStartSimpleNew(code, closeIdx);

        System.out.println("期望的左括号位置: " + expectedOpenIdx + " ('" + code.charAt(expectedOpenIdx) + "')");
        System.out.println("旧算法识别的位置: " + oldResult + (oldResult >= 0 ? " ('" + code.charAt(oldResult) + "')" : " (未找到)"));
        System.out.println("新算法识别的位置: " + newResult + (newResult >= 0 ? " ('" + code.charAt(newResult) + "')" : " (未找到)"));

        if (newResult == expectedOpenIdx) {
            System.out.println("【成功】新算法匹配正确！");
        } else {
            System.out.println("【失败】新算法匹配错误！！！");
        }

        if (oldResult == expectedOpenIdx) {
            System.out.println("注：旧算法也正确。");
        } else {
            System.out.println("注：旧算法匹配失败（符合预期，它无法处理干扰）。");
        }
        System.out.println();
    }
}

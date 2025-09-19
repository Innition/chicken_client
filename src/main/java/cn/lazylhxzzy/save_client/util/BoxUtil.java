package cn.lazylhxzzy.save_client.util;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.fusesource.jansi.Ansi;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import static org.fusesource.jansi.internal.Kernel32.GetConsoleScreenBufferInfo;


@NoArgsConstructor
@Setter
public class BoxUtil {

    private String content;
    private int width;
    private int innerWidth;
    private Ansi.Color color = Ansi.Color.WHITE;
    public BoxUtil(String content, int width){
        this.content = content;
        this.width = width;
        this.innerWidth = width - 2; // 内部可用宽度（减去两侧边框）
    }

    /**
     * 打印带框的内容
     *
     */
    public void printTopBorder(){
        System.out.println(Ansi.ansi().fg(color).a("┌").a("─".repeat(innerWidth)).a("┐").reset());
    }
    public void printBottomBorder(){
        System.out.println(Ansi.ansi().fg(color).a("└").a("─".repeat(innerWidth)).a("┘").reset());
    }
    public void printBox(String contentParam) {
        this.content = (contentParam == null)? this.content : contentParam;
        if (width < 4) {
            throw new IllegalArgumentException("Width must be at least 4 to accommodate borders.");
        }

        List<String> lines = wrapText(content, innerWidth);

        // 打印顶部边框
        printTopBorder();
        // 打印内容行
        for (String line : lines) {
            System.out.println(Ansi.ansi().fg(color).a("│").reset().a(line).cursorToColumn(width).fg(color).a("│").reset());
        }
        // 打印底部边框
        printBottomBorder();
    }

    public void addContent(String content) {
        List<String> lines = wrapText(content, innerWidth);
        System.out.print(Ansi.ansi().cursorUp(1).eraseLine().cursorToColumn(0));
        for (String line : lines) {
            System.out.println(
                    Ansi.ansi().eraseLine().cursorToColumn(0)
                            .fg(color).a("│").reset()
                            .a(line).cursorToColumn(width)
                            .fg(color).a("│").reset()
            );
        }
        // 打印底部边框
        System.out.println(Ansi.ansi().fg(color).a("└").a("─".repeat(innerWidth)).a("┘").reset());
    }

    public void updateContent(String content, int lineUpNum) {
        System.out.print(Ansi.ansi().cursorUp(lineUpNum).eraseLine().cursorToColumn(0));
             System.out.println(
                     Ansi.ansi().eraseLine().cursorToColumn(0)
                     .fg(color).a("│").reset()
                     .a(content).cursorToColumn(width)
                     .fg(color).a("│").reset()
             );
        System.out.print(Ansi.ansi().cursorDown(lineUpNum).eraseLine().cursorToColumn(0));
    }
    /**
     * 根据宽度自动换行文本
     *
     * @param text 文本内容
     * @param width 每行的最大宽度
     * @return 换行后的文本行列表
     */
    private List<String> wrapText(String text, int width) {
        List<String> allLines = List.of(text.split("\r\n"));
        List<String> lines = new ArrayList<>();
        for (String line : allLines) {
            StringBuilder currentLine = new StringBuilder();
            int currentWidth = 0;
            for (char c : line.toCharArray()) {
                // 计算字符宽度（中文字符占 2，其他字符占 1）
                int charWidth = isChinese(c) ? 2 : 1;
                if (currentWidth + charWidth > width) {
                    // 当前行已满，保存并开始新行
                    lines.add(currentLine.toString());
                    currentLine = new StringBuilder();
                    currentWidth = 0;
                }
                currentLine.append(c);
                currentWidth += charWidth;
            }

            // 添加最后一行
            if (!currentLine.isEmpty()) {
                lines.add(currentLine.toString());
            }
        }
      return lines;
    }


    /**
     * 判断字符是否是中文
     *
     * @param c 字符
     * @return 是否是中文
     */
    private static boolean isChinese(char c) {
        return Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN;
    }


}

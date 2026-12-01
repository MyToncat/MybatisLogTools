package com.devtoolbox.tools;

import com.devtoolbox.core.Algorithms;
import com.devtoolbox.core.ToolPanel;
import com.devtoolbox.core.ToolShell;
import com.devtoolbox.core.Ui;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.Base64;

/**
 * JWT 解析工具：Base64URL 解码 header / payload 并美化 JSON，展示签发与过期时间。
 * 仅做解码展示，不校验签名。
 */
public class JwtTool extends ToolPanel {

    private JTextArea input;
    private JTextArea headerOut;
    private JTextArea payloadOut;
    private JTextField signField;
    private JLabel infoLabel;

    public JwtTool() {
        super("jwt", "JWT 解析", "开发工具",
                "解码 JWT 的 Header 与 Payload（Base64URL + JSON 美化），显示签发 / 过期时间与剩余有效期。");
    }

    @Override
    protected void build(ToolShell shell) {
        input = new JTextArea();
        input.setFont(Ui.MONO_FONT);
        input.setLineWrap(true);

        headerOut = readonly();
        payloadOut = readonly();
        signField = new JTextField();
        signField.setFont(Ui.MONO_FONT);
        signField.setEditable(false);
        signField.setBackground(new java.awt.Color(0xF0, 0xF3, 0xF8));

        infoLabel = new JLabel(" ");
        infoLabel.setFont(Ui.STATUS_FONT);
        infoLabel.setForeground(Ui.SUBTLE);

        shell.addContent(new JLabel("JWT（可直接粘贴带 Bearer 前缀的 token）"), "growx");
        shell.addContent(new JScrollPane(input), "growx, hmin 70");
        shell.addContent(infoLabel, "growx, gaptop 8");

        JPanel dual = new JPanel(new MigLayout("inset 0, fillx, wrap 2, gap 12", "[grow][grow]", "[]0[]"));
        dual.add(new JLabel("Header"), "growx");
        dual.add(new JLabel("Payload"), "growx");
        dual.add(new JScrollPane(headerOut), "grow, hmin 190");
        dual.add(new JScrollPane(payloadOut), "grow, hmin 190");
        shell.addContent(dual, "grow, gaptop 8");

        shell.addContent(new JLabel("Signature（未校验，仅展示原始串）"), "growx, gaptop 10");
        shell.addContent(signField, "growx");

        JButton parseBtn = new JButton("解析");
        JButton clrBtn = new JButton("清空");
        ToolShell.styleButton(clrBtn, false);
        parseBtn.addActionListener(e -> parse(shell));
        clrBtn.addActionListener(e -> {
            input.setText("");
            headerOut.setText("");
            payloadOut.setText("");
            signField.setText("");
            infoLabel.setText(" ");
            shell.setStatus("已清空", ToolShell.StatusType.INFO);
        });
        shell.addHeaderButton(parseBtn);
        shell.addHeaderButton(clrBtn);

        input.setText(demoToken());
        parse(shell);
    }

    @Override
    public void seedDemo() {
        parse(null);
    }

    private void parse(ToolShell shell) {
        String token = input.getText();
        if (token.trim().isEmpty()) {
            status(shell, "请粘贴 JWT", ToolShell.StatusType.INFO);
            return;
        }
        try {
            Algorithms.JwtResult r = Algorithms.jwtDecode(token);
            headerOut.setText(r.header);
            payloadOut.setText(r.payload);
            headerOut.setCaretPosition(0);
            payloadOut.setCaretPosition(0);
            signField.setText(r.hasSignature ? r.signature : "（无签名段）");
            signField.setCaretPosition(0);
            infoLabel.setText(buildInfo(r));
            infoLabel.setForeground(r.expired ? Ui.ERROR : Ui.SUCCESS);
            status(shell, r.expired ? "解析完成：token 已过期" : "解析完成：token 有效",
                    r.expired ? ToolShell.StatusType.ERROR : ToolShell.StatusType.SUCCESS);
        } catch (Exception ex) {
            headerOut.setText("");
            payloadOut.setText("");
            signField.setText("");
            infoLabel.setText(" ");
            status(shell, "解析失败：" + ex.getMessage(), ToolShell.StatusType.ERROR);
        }
    }

    private String buildInfo(Algorithms.JwtResult r) {
        StringBuilder sb = new StringBuilder();
        sb.append("算法 ").append(r.alg == null ? "未知" : r.alg);
        if (r.typ != null) {
            sb.append(" · 类型 ").append(r.typ);
        }
        ZoneId zone = ZoneId.systemDefault();
        if (r.iat != null) {
            sb.append(" · 签发 ").append(Algorithms.tsToDate(r.iat, true, zone));
        }
        if (r.nbf != null) {
            sb.append(" · 生效 ").append(Algorithms.tsToDate(r.nbf, true, zone));
        }
        if (r.exp != null) {
            sb.append(" · 过期 ").append(Algorithms.tsToDate(r.exp, true, zone));
            sb.append("（").append(remainText(r.exp)).append("）");
        } else {
            sb.append(" · 无 exp（长期有效）");
        }
        return sb.toString();
    }

    private String remainText(long exp) {
        long diff = exp - System.currentTimeMillis() / 1000;
        if (diff <= 0) {
            return "已过期 " + human(-diff);
        }
        return "剩余 " + human(diff);
    }

    private String human(long sec) {
        long d = sec / 86400;
        long h = (sec % 86400) / 3600;
        long m = (sec % 3600) / 60;
        if (d > 0) {
            return d + " 天 " + h + " 小时";
        }
        if (h > 0) {
            return h + " 小时 " + m + " 分钟";
        }
        return Math.max(m, 1) + " 分钟";
    }

    private JTextArea readonly() {
        JTextArea a = new JTextArea();
        a.setFont(Ui.MONO_FONT);
        a.setEditable(false);
        a.setLineWrap(false);
        a.setBackground(new java.awt.Color(0xF0, 0xF3, 0xF8));
        return a;
    }

    /** 生成一个演示用的 token（2 小时有效期）。 */
    private static String demoToken() {
        long now = System.currentTimeMillis() / 1000;
        String header = b64("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload = b64("{\"sub\":\"10086\",\"name\":\"张三\",\"role\":\"admin\",\"iat\":" + now
                + ",\"exp\":" + (now + 7200) + "}");
        return header + "." + payload + ".SflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_adQssw5c";
    }

    private static String b64(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }

    private void status(ToolShell shell, String msg, ToolShell.StatusType type) {
        if (shell != null) {
            shell.setStatus(msg, type);
        }
    }
}

package org.xptm.panchat;

import java.awt.Color;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.WindowEvent;
import java.awt.event.WindowFocusListener;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.text.DefaultCaret;

/**
 * The chat window used by both the server and the client.
 *
 * <p>The window shows the chat log, the message input, and the list of connected users. The window
 * sends typed messages through a callback so that it does not know if it belongs to a server or a
 * client.
 *
 * <p>[1] Sends a status line through the send callback only when the callback exists.
 * <p>[2] Handles the keyboard shortcuts: Shift+Enter adds a new line, Enter sends, Ctrl+X exits.
 */
public class ChatWindow extends JFrame
    implements ActionListener, KeyListener, FocusListener {

  private static final String DEFAULT_PLACEHOLDER = "Write Message here";

  private final String userName;
  private final Consumer<String> sendCallback;
  private final JTextArea chatLog = new JTextArea();
  private final JTextArea messageInput = new JTextArea();
  private final JButton sendButton = new JButton("Send");
  private final DefaultListModel<String> userModel = new DefaultListModel<>();
  private final JList<String> userList = new JList<>(userModel);
  private final JLabel usersLabel = new JLabel("Connected users (0)");
  private final JMenuItem logOutItem = new JMenuItem("Log Out");
  private final JMenuItem shortcutKeysItem = new JMenuItem("Shortcut Keys");
  private final JMenuItem aboutItem = new JMenuItem("About");
  private String placeholder = DEFAULT_PLACEHOLDER;

  /**
   * Creates a chat window.
   *
   * @param title the window mode name, for example {@code Server} or {@code Chat}
   * @param userName the local user name; an empty name uses the plain {@code Pan Chat} title
   * @param sendCallback the callback that sends a typed message; it can be null
   */
  public ChatWindow(String title, String userName, Consumer<String> sendCallback) {
    super(windowTitle(title, userName));
    this.userName = userName == null ? "" : userName;
    this.sendCallback = sendCallback;

    setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    setBounds(0, 0, 615, 470);
    setResizable(false);
    setLayout(null);

    buildChatLog();
    buildMessageInput();
    buildUserList();
    buildMenuBar();
    // buildWindowFocusListener();
  }

  /**
   * Builds the window title.
   *
   * @param mode the window mode name
   * @param userName the local user name
   * @return {@code Pan Chat} when the name is empty, otherwise {@code Pan Chat - <mode>}
   */
  private static String windowTitle(String mode, String userName) {
    if (userName == null || userName.isBlank()) {
      return "Pan Chat";
    }
    return "Pan Chat - " + mode;
  }

  /** Builds the chat log area. */
  private void buildChatLog() {
    chatLog.setEditable(false);
    chatLog.setBackground(Color.BLACK);
    chatLog.setForeground(Color.WHITE);
    chatLog.setLineWrap(true);
    chatLog.setWrapStyleWord(true);
    chatLog.addFocusListener(this);
    DefaultCaret caret = (DefaultCaret) chatLog.getCaret();
    caret.setUpdatePolicy(DefaultCaret.ALWAYS_UPDATE);

    JScrollPane scrollPane = new JScrollPane(chatLog);
    scrollPane.setBounds(0, 0, 400, 200);
    scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
    add(scrollPane);
  }

  /** Builds the message input area and the send button. */
  private void buildMessageInput() {
    messageInput.setBackground(Color.LIGHT_GRAY);
    messageInput.setForeground(Color.BLACK);
    messageInput.setLineWrap(true);
    messageInput.setWrapStyleWord(true);
    messageInput.setText(placeholder);
    messageInput.addFocusListener(this);
    messageInput.addKeyListener(this);

    JScrollPane scrollPane = new JScrollPane(messageInput);
    scrollPane.setBounds(0, 200, 400, 200);
    scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
    add(scrollPane);

    sendButton.setBounds(0, 400, 400, 40);
    sendButton.addActionListener(this);
    add(sendButton);
  }

  /** Builds the connected users label and list. */
  private void buildUserList() {
    usersLabel.setBounds(405, 0, 200, 20);
    add(usersLabel);

    JScrollPane scrollPane = new JScrollPane(userList);
    scrollPane.setBounds(405, 25, 200, 415);
    add(scrollPane);
  }

  /** Builds the menu bar. */
  private void buildMenuBar() {
    JMenuBar menuBar = new JMenuBar();

    JMenu messengerMenu = new JMenu("Messenger");
    messengerMenu.add(logOutItem);
    logOutItem.addActionListener(this);
    menuBar.add(messengerMenu);

    JMenu helpMenu = new JMenu("Help");
    shortcutKeysItem.addActionListener(this);
    aboutItem.addActionListener(this);
    helpMenu.add(shortcutKeysItem);
    helpMenu.add(aboutItem);
    menuBar.add(helpMenu);

    setJMenuBar(menuBar);
  }

  /** Adds the window focus listener that sends focus status lines. */
  private void buildWindowFocusListener() {
    addWindowFocusListener(new WindowFocusListener() {
      @Override
      public void windowGainedFocus(WindowEvent e) {
        if (!chatLog.getText().isEmpty()) {
          // See note [1] in the class docstring
          sendIfOpen("\t<<<" + ChatWindow.this.userName
              + ": Focusing to Communication>>>");
        }
      }

      @Override
      public void windowLostFocus(WindowEvent e) {
        if (!chatLog.getText().isEmpty()) {
          // See note [1] in the class docstring
          sendIfOpen("\t<<<" + ChatWindow.this.userName
              + ": Ignoring to Communication>>>");
        }
      }
    });
  }

  /**
   * Appends one line to the chat log.
   *
   * @param line the line to add
   */
  public void appendLine(String line) {
    SwingUtilities.invokeLater(() -> chatLog.append(line + "\n"));
  }

  /**
   * Replaces the connected user list and updates its label count.
   *
   * @param names the connected user names
   */
  public void setUsers(List<String> names) {
    SwingUtilities.invokeLater(() -> {
      userModel.clear();
      for (String name : names) {
        userModel.addElement(name);
      }
      usersLabel.setText("Connected users (" + names.size() + ")");
    });
  }

  /**
   * Sets the placeholder text shown in an empty message input.
   *
   * @param text the new placeholder text
   */
  public void setPlaceholder(String text) {
    String previous = placeholder;
    placeholder = text;
    SwingUtilities.invokeLater(() -> {
      String current = messageInput.getText();
      if (current.isEmpty() || current.equals(previous)) {
        messageInput.setText(placeholder);
      }
    });
  }

  @Override
  public void actionPerformed(ActionEvent e) {
    Object source = e.getSource();
    if (source == sendButton) {
      sendMessage();
    } else if (source == logOutItem) {
      System.exit(0);
    } else if (source == shortcutKeysItem) {
      JOptionPane.showMessageDialog(this,
          "(shift+Enter) for new line while writing message"
              + "\n(ctrl+x) for quit");
    } else if (source == aboutItem) {
      JOptionPane.showMessageDialog(this, "Pan Chat v1.0\nCreated by xPTM");
    }
  }

  @Override
  public void keyTyped(KeyEvent e) {
  }

  @Override
  public void keyReleased(KeyEvent e) {
  }

  @Override
  public void keyPressed(KeyEvent e) {
    // See note [2] in the class docstring
    if ((e.getKeyCode() == KeyEvent.VK_ENTER) && e.isShiftDown()) {
      messageInput.append("\n");
      e.consume();
    } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
      sendMessage();
      e.consume();
    } else if ((e.getKeyCode() == KeyEvent.VK_X) && e.isControlDown()) {
      System.exit(0);
    }
  }

  @Override
  public void focusGained(FocusEvent e) {
    if (e.getSource() == chatLog) {
      if (!(chatLog.getText().isEmpty() || chatLog.getText().equals("Connected!"))) {
        // See note [1] in the class docstring
        sendIfOpen(" ***" + userName + ": The Msg is being read......***");
      }
    } else if (e.getSource() == messageInput) {
      if (messageInput.getText().equals(placeholder)) {
        messageInput.setText("");
      } else {
        // See note [1] in the class docstring
        sendIfOpen(" ***" + userName + ": The Msg is being typed......***");
      }
    }
  }

  @Override
  public void focusLost(FocusEvent e) {
  }

  /** Sends the text in the message input through the callback and clears the input. */
  private void sendMessage() {
    String text = messageInput.getText();
    if (text.isEmpty() || text.equals(placeholder)) {
      return;
    }
    sendIfOpen(text);
    messageInput.setText("");
    messageInput.setCaretPosition(0);
  }

  /**
   * Calls the send callback only when it exists.
   *
   * @param text the text to send
   */
  private void sendIfOpen(String text) {
    if (sendCallback != null) {
      sendCallback.accept(text);
    }
  }
}

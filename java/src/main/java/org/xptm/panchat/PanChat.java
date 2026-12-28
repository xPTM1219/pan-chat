package org.xptm.panchat;

import javax.swing.JOptionPane;

/**
 * The Pan Chat entry point.
 *
 * <p>This program starts the server or the client in one chat window, after the user selects the
 * mode and enters a user name.
 *
 * <p>[1] Exits with code 0 when the mode dialog is cancelled or closed.
 */
public final class PanChat {

  private PanChat() {}

  /**
   * Shows the mode dialog and starts the server or the client.
   *
   * @param args ignored
   */
  public static void main(String[] args) {
    String[] modes = {"Server", "Chat"};
    int choice = JOptionPane.showOptionDialog(null, "Start this instance as:", "Pan Chat",
        JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, modes, "Chat");
    // See note [1] in the class docstring
    if (choice == JOptionPane.CLOSED_OPTION || choice < 0) {
      System.exit(0);
    }

    String userName = JOptionPane.showInputDialog("User Name");
    if (userName == null || userName.isBlank()) {
      System.exit(0);
    }
    userName = userName.trim();

    if (choice == 0) {
      new PanChatServer(userName).start();
    } else {
      String host = (String) JOptionPane.showInputDialog(null, "Enter Server IpAddress",
          "Pan Chat", JOptionPane.QUESTION_MESSAGE, null, null, "127.0.0.1");
      if (host == null || host.isBlank()) {
        System.exit(0);
      }
      new PanChatClient(userName, host.trim()).start();
    }
  }
}

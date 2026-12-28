package org.xptm.panchat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.lang.reflect.InvocationTargetException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.swing.SwingUtilities;

/**
 * The Pan Chat client.
 *
 * <p>The client connects to one server, sends the login line, and shows the messages and the
 * connected user list from the server.
 *
 * <p>[1] Shows an unknown protocol line as chat text and does not discard it.
 */
public class PanChatClient {

  private final String userName;
  private final String host;
  private volatile PrintWriter writer;
  private volatile Socket socket;
  private volatile ChatWindow window;

  /**
   * Creates a client instance.
   *
   * @param userName the local user name
   * @param host the server host name or IP address
   */
  public PanChatClient(String userName, String host) {
    this.userName = userName;
    this.host = host;
  }

  /**
   * Starts the client window and the network thread.
   *
   * <p>The window is created on the event dispatch thread first, then the network thread starts.
   */
  public void start() {
    try {
      if (SwingUtilities.isEventDispatchThread()) {
        createWindow();
      } else {
        SwingUtilities.invokeAndWait(this::createWindow);
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return;
    } catch (InvocationTargetException e) {
      e.printStackTrace();
      return;
    }
    Thread networkThread = new Thread(this::connectAndRead, "panchat-client-network");
    networkThread.start();
  }

  /** Creates and shows the client chat window. */
  private void createWindow() {
    window = new ChatWindow("Chat", userName, this::sendFromWindow);
    window.setVisible(true);
  }

  /**
   * Sends one typed line to the server.
   *
   * <p>The client does not add a {@code Me:} line locally. The server sends each message to the
   * sender too, so the message appears once as {@code <name> :<text>}.
   *
   * @param text the message text
   */
  private void sendFromWindow(String text) {
    PrintWriter currentWriter = writer;
    if (currentWriter == null) {
      return;
    }
    currentWriter.println(text);
  }

  /**
   * Connects to the server, sends the login line, and reads server lines until the connection
   * closes.
   */
  private void connectAndRead() {
    try {
      Socket currentSocket = new Socket(host, Protocol.PORT);
      socket = currentSocket;
      PrintWriter currentWriter = new PrintWriter(
          new OutputStreamWriter(currentSocket.getOutputStream(), StandardCharsets.UTF_8), true);
      writer = currentWriter;
      currentWriter.println(Protocol.login(userName));

      BufferedReader reader = new BufferedReader(
          new InputStreamReader(currentSocket.getInputStream(), StandardCharsets.UTF_8));
      String line;
      while ((line = reader.readLine()) != null) {
        handleServerLine(line);
      }
      disconnect();
    } catch (IOException e) {
      disconnect();
    }
  }

  /**
   * Handles one protocol line from the server.
   *
   * @param line the protocol line
   */
  private void handleServerLine(String line) {
    Protocol.Message message = Protocol.parse(line);
    if (Protocol.USERS.equals(message.prefix())) {
      setUsersFromPayload(message.payload());
    } else if (Protocol.MSG.equals(message.prefix())) {
      ChatWindow currentWindow = window;
      if (currentWindow != null) {
        currentWindow.appendLine(message.payload());
      }
    } else {
      // See note [1] in the class docstring
      ChatWindow currentWindow = window;
      if (currentWindow != null) {
        currentWindow.appendLine(line);
      }
    }
  }

  /**
   * Splits a user list payload on commas and updates the user list.
   *
   * @param payload the comma-separated user names
   */
  private void setUsersFromPayload(String payload) {
    List<String> userNames = new ArrayList<>();
    if (!payload.isEmpty()) {
      for (String name : payload.split(",")) {
        if (!name.isEmpty()) {
          userNames.add(name);
        }
      }
    }
    ChatWindow currentWindow = window;
    if (currentWindow != null) {
      currentWindow.setUsers(userNames);
    }
  }

  /** Closes the socket and shows the disconnected state in the chat window. */
  private void disconnect() {
    Socket currentSocket = socket;
    if (currentSocket != null) {
      try {
        currentSocket.close();
      } catch (IOException e) {
        // Ignore close errors.
      }
    }
    socket = null;
    writer = null;
    ChatWindow currentWindow = window;
    if (currentWindow != null) {
      currentWindow.appendLine("Disconnected from server");
      currentWindow.setUsers(List.of());
    }
  }
}

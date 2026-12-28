package org.xptm.panchat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.lang.reflect.InvocationTargetException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.SwingUtilities;

/**
 * The Pan Chat server.
 *
 * <p>The server accepts many clients at the same time. It sends each chat message to all clients
 * and sends the connected user list on each join and each leave. The server window is also a chat
 * window, so the server user can send messages to all clients.
 *
 * <p>[1] Uses the name {@code Anon} when the login payload is empty.
 * <p>[2] Broadcasts each client line as {@code MSG|<name> :<text>} to all clients, including the
 *     sender, and adds the same text to the server window.
 * <p>[3] Removes the client by its socket, not by its name, because two clients can use the same
 *     name.
 */
public class PanChatServer {

  private final String serverName;
  private final Map<Socket, PrintWriter> clients = new ConcurrentHashMap<>();
  private final Map<Socket, String> names = new ConcurrentHashMap<>();
  private volatile ChatWindow window;

  /**
   * Creates a server instance.
   *
   * @param serverName the name shown for messages sent from the server window
   */
  public PanChatServer(String serverName) {
    this.serverName = serverName;
  }

  /**
   * Starts the server window and the accept loop.
   *
   * <p>The window is created on the event dispatch thread first, then the accept thread starts.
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
    Thread acceptThread = new Thread(this::acceptLoop, "panchat-accept");
    acceptThread.start();
  }

  /** Creates and shows the server chat window. */
  private void createWindow() {
    window = new ChatWindow("Server", serverName, this::sendFromServerWindow);
    window.setVisible(true);
  }

  /**
   * Accepts client connections until the server socket closes.
   */
  private void acceptLoop() {
    try (ServerSocket serverSocket = new ServerSocket(Protocol.PORT)) {
      try {
        System.out.println("Pan Chat server listening on "
            + serverSocket.getInetAddress().getLocalHost() + ":" + Protocol.PORT);
      } catch (IOException e) {
        System.out.println("Pan Chat server listening on port " + Protocol.PORT);
      }
      while (!serverSocket.isClosed()) {
        Socket socket = serverSocket.accept();
        handleClient(socket);
      }
    } catch (IOException e) {
      System.err.println("Server accept loop stopped: " + e.getMessage());
    }
  }

  /**
   * Registers one client socket and starts its reader thread.
   *
   * @param socket the new client socket
   */
  private void handleClient(Socket socket) {
    PrintWriter writer;
    try {
      writer = new PrintWriter(
          new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
    } catch (IOException e) {
      closeQuietly(socket);
      return;
    }
    clients.put(socket, writer);
    Thread readerThread = new Thread(() -> readClient(socket), "panchat-client-" + socket.getPort());
    readerThread.setDaemon(true);
    readerThread.start();
  }

  /**
   * Reads lines from one client until the connection closes.
   *
   * <p>The first line is the login line. Each later line is a chat message that the server
   * broadcasts with the sender name.
   *
   * @param socket the client socket
   */
  private void readClient(Socket socket) {
    try (socket) {
      BufferedReader reader = new BufferedReader(
          new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
      String firstLine = reader.readLine();
      if (firstLine == null) {
        return;
      }
      Protocol.Message loginMessage = Protocol.parse(firstLine);
      String name = loginMessage.payload().trim();
      if (name.isEmpty()) {
        // See note [1] in the class docstring
        name = "Anon";
      }
      names.put(socket, name);
      broadcastUsers();
      String line;
      while ((line = reader.readLine()) != null) {
        // See note [2] in the class docstring
        String text = name + " :" + line;
        broadcast(Protocol.msg(text));
        ChatWindow currentWindow = window;
        if (currentWindow != null) {
          currentWindow.appendLine(text);
        }
      }
    } catch (IOException e) {
      // The connection ended or failed. The finally block removes the client.
    } finally {
      // See note [3] in the class docstring
      clients.remove(socket);
      names.remove(socket);
      broadcastUsers();
      closeQuietly(socket);
    }
  }

  /**
   * Sends the current connected user list to every client and the server window.
   */
  private void broadcastUsers() {
    List<String> userNames = new ArrayList<>(names.values());
    String line = Protocol.users(userNames);
    for (PrintWriter writer : clients.values()) {
      writer.println(line);
    }
    ChatWindow currentWindow = window;
    if (currentWindow != null) {
      currentWindow.setUsers(userNames);
    }
  }

  /**
   * Sends one protocol line to every client.
   *
   * @param line the protocol line
   */
  private void broadcast(String line) {
    for (PrintWriter writer : clients.values()) {
      writer.println(line);
    }
  }

  /**
   * Sends a message typed in the server window to all clients and adds it to the server log.
   *
   * @param text the message text
   */
  private void sendFromServerWindow(String text) {
    broadcast(Protocol.msg(serverName + " :" + text));
    ChatWindow currentWindow = window;
    if (currentWindow != null) {
      currentWindow.appendLine("Me: " + text);
    }
  }

  /**
   * Closes a socket and ignores the close error.
   *
   * @param socket the socket to close
   */
  private static void closeQuietly(Socket socket) {
    try {
      socket.close();
    } catch (IOException e) {
      // Ignore close errors.
    }
  }
}

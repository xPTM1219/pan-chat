package org.xptm.panchat;

import java.util.Collection;

/**
 * Defines the line-based text protocol used between the server and the clients.
 *
 * <p>Each message is one UTF-8 line. The message type is separated from the payload by the first
 * {@code |} character. The payload can contain more {@code |} characters.
 *
 * <p>[1] Splits a line at the first separator and keeps the rest of the line as the payload.
 */
public final class Protocol {

  /** TCP port used by the server. */
  public static final int PORT = 8888;

  /** Message type for the first line sent by a client: {@code LOGIN|<name>}. */
  public static final String LOGIN = "LOGIN";

  /** Message type for a chat line sent by the server: {@code MSG|<text>}. */
  public static final String MSG = "MSG";

  /** Message type for the connected user list: {@code USERS|<name1>,<name2>,...}. */
  public static final String USERS = "USERS";

  private static final char SEPARATOR = '|';

  private Protocol() {}

  /**
   * Builds a login line.
   *
   * @param name the user name
   * @return the protocol line {@code LOGIN|<name>}
   */
  public static String login(String name) {
    return LOGIN + SEPARATOR + name;
  }

  /**
   * Builds a chat line.
   *
   * @param text the message text
   * @return the protocol line {@code MSG|<text>}
   */
  public static String msg(String text) {
    return MSG + SEPARATOR + text;
  }

  /**
   * Builds a connected user list line.
   *
   * @param names the connected user names
   * @return the protocol line {@code USERS|<name1>,<name2>,...}; the payload is empty for an empty
   *     list
   */
  public static String users(Collection<String> names) {
    return USERS + SEPARATOR + String.join(",", names);
  }

  /**
   * Splits a protocol line into its type and payload at the first separator.
   *
   * @param line the protocol line
   * @return the parsed message; if the line has no separator, the payload is empty
   */
  public static Message parse(String line) {
    // See note [1] in the class docstring
    int index = line.indexOf(SEPARATOR);
    if (index < 0) {
      return new Message(line, "");
    }
    return new Message(line.substring(0, index), line.substring(index + 1));
  }

  /**
   * A parsed protocol line.
   *
   * @param prefix the message type before the first separator
   * @param payload everything after the first separator
   */
  public record Message(String prefix, String payload) {}
}

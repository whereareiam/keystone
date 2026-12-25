package me.whereareiam.keystone.common.render;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * The frames of the kinds of messages, as texts anyone may write otherwise: a plugin's language files, or a network for
 * every plugin at once.
 */
@Messages("frame")
public interface FrameMessages {
	/**
	 * Frames the answer to what the reader did.
	 */
	@Default("<topic>{topic}</topic> <bar>|</bar> <text>{text}</text>")
	Message answer(Message topic, Value text);

	/**
	 * Frames what the reader did not ask for.
	 */
	@Default("<topic>{topic}</topic> <bar>|</bar> <text>{text}</text>")
	Message notice(Message topic, Value text);

	/**
	 * Frames what the reader should take care of.
	 */
	@Default("<topic>{topic}</topic> <bar>|</bar> <text>{text}</text>")
	Message warning(Message topic, Value text);

	/**
	 * Frames why something did not happen.
	 */
	@Default("<topic>{topic}</topic> <bar>|</bar> <text>{text}</text>")
	Message refusal(Message topic, Value text);

	/**
	 * Frames several lines read at leisure, which begin with a heading of their own.
	 */
	@Default({" ", "<text>{text}</text>", " "})
	Message sheet(Value text);

	/**
	 * Frames why the reader was disconnected.
	 */
	@Default("<text>{text}</text>")
	Message farewell(Value text);
}

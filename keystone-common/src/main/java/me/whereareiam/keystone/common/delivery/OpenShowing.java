package me.whereareiam.keystone.common.delivery;

import me.whereareiam.keystone.Showing;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * What one send shows, collected while its parts are shown. What is added after it was closed, such as by a part
 * shown at the same moment, is taken down at once.
 */
final class OpenShowing implements Showing {
	private final List<Runnable> closes = new ArrayList<>();
	private boolean closed;

	void add(@NotNull Runnable close) {
		if (!keep(close)) close.run();
	}

	synchronized boolean isClosed() {
		return closed;
	}

	@Override
	public void close() {
		RuntimeException failure = null;
		for (Runnable close : take()) {
			try {
				close.run();
			} catch (RuntimeException exception) {
				if (failure == null) failure = exception;
				else failure.addSuppressed(exception);
			}
		}

		if (failure != null) throw failure;
	}

	private synchronized boolean keep(Runnable close) {
		if (closed) return false;

		return closes.add(close);
	}

	private synchronized List<Runnable> take() {
		closed = true;
		List<Runnable> taken = List.copyOf(closes);
		closes.clear();

		return taken;
	}
}

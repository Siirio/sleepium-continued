package dev.lull.merged.compat.core;

public final class StacklessNumberFormatException extends NumberFormatException {
   private static final long serialVersionUID = 1L;

   public StacklessNumberFormatException(String message) {
      super(message);
   }

   @Override
   public synchronized Throwable fillInStackTrace() {
      return this;
   }
}

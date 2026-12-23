package dev.lull.merged.compat.core;

import java.util.function.Function;

/**
 * One lookup by class name that keeps its ClassNotFoundException: the same name fails again without a new search. A found
 * class and any other failure are asked for again each time. For callers that drop the exception. One thread.
 */
public final class MissingClassMemo {
   private String name;
   private ClassNotFoundException failure;

   /** {@code lookup} fails as Class.forName does (a checked exception thrown through a functional interface) */
   public Class<?> find(String asked, Function<String, Class<?>> lookup) throws ClassNotFoundException {
      if (failure != null && asked.equals(name)) {
         throw failure;
      }

      try {
         return lookup.apply(asked);
      } catch (Exception e) {
         if (e instanceof ClassNotFoundException missing) {
            name = asked;
            failure = missing;
         }

         throw e;
      }
   }
}

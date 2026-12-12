package org.embeddedt.embeddium.extras.bakedbe.chunk;

import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.SectionPos;

public class ChunkTaskHolder {
   private static final Map<SectionPos, Queue<Runnable>> tasks = new ConcurrentHashMap<>();

   public static void addTask(SectionPos pos, Runnable task) {
      tasks.computeIfAbsent(pos, k -> new ConcurrentLinkedQueue<>()).add(task);
   }

   public static void executeTasks(SectionPos pos) {
      if (!tasks.isEmpty()) {
         Queue<Runnable> taskQueue = tasks.remove(pos);
         Runnable task;
         if (taskQueue != null) {
            while ((task = taskQueue.poll()) != null) {
               task.run();
            }
         }
      }
   }

   public static void clearTasks() {
      tasks.clear();
   }

   public static void clearTasks(SectionPos pos) {
      tasks.remove(pos);
   }
}

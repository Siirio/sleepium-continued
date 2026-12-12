package dev.lull.merged.compat.core;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.util.NoSuchElementException;
import java.util.function.Consumer;

public final class InsertionOrderedLinkedSet<K> extends ObjectLinkedOpenHashSet<K> {
   private ObjectArrayList<K> order;

   public InsertionOrderedLinkedSet(int expected) {
      super(expected);
      this.order = new ObjectArrayList(expected);
   }

   public boolean add(K key) {
      boolean added = super.add(key);
      ObjectArrayList<K> keys = this.order;
      if (added && keys != null) {
         keys.add(key);
      }

      return added;
   }

   public K addOrGet(K key) {
      this.order = null;
      return (K)super.addOrGet(key);
   }

   public boolean remove(Object key) {
      this.order = null;
      return super.remove(key);
   }

   public K removeFirst() {
      this.order = null;
      return (K)super.removeFirst();
   }

   public K removeLast() {
      this.order = null;
      return (K)super.removeLast();
   }

   public boolean addAndMoveToFirst(K key) {
      this.order = null;
      return super.addAndMoveToFirst(key);
   }

   public boolean addAndMoveToLast(K key) {
      this.order = null;
      return super.addAndMoveToLast(key);
   }

   public void clear() {
      this.order = null;
      super.clear();
   }

   public ObjectListIterator<K> iterator() {
      ObjectArrayList<K> keys = this.order;
      return (ObjectListIterator<K>)(keys == null ? super.iterator() : new InsertionOrderedLinkedSet.OrderIterator(keys.elements(), keys.size()));
   }

   public ObjectListIterator<K> iterator(K from) {
      this.order = null;
      return super.iterator(from);
   }

   public InsertionOrderedLinkedSet<K> clone() {
      InsertionOrderedLinkedSet<K> copy = (InsertionOrderedLinkedSet<K>)super.clone();
      ObjectArrayList<K> keys = this.order;
      copy.order = keys == null ? null : keys.clone();
      return copy;
   }

   public void forEach(Consumer<? super K> action) {
      ObjectArrayList<K> keys = this.order;
      if (keys == null) {
         super.forEach(action);
      } else {
         K[] elements = (K[])keys.elements();
         int size = keys.size();

         for (int i = 0; i < size; i++) {
            action.accept(elements[i]);
         }
      }
   }

   private final class OrderIterator implements ObjectListIterator<K> {
      private final K[] elements;
      private final int size;
      private int next;
      private int last = -1;

      private OrderIterator(K[] elements, int size) {
         this.elements = elements;
         this.size = size;
      }

      public boolean hasNext() {
         return this.next < this.size;
      }

      public boolean hasPrevious() {
         return this.next > 0;
      }

      public K next() {
         if (this.next >= this.size) {
            throw new NoSuchElementException();
         } else {
            this.last = this.next;
            return this.elements[this.next++];
         }
      }

      public K previous() {
         if (this.next <= 0) {
            throw new NoSuchElementException();
         } else {
            this.last = --this.next;
            return this.elements[this.next];
         }
      }

      public int nextIndex() {
         return this.next;
      }

      public int previousIndex() {
         return this.next - 1;
      }

      public void remove() {
         if (this.last < 0) {
            throw new IllegalStateException();
         } else {
            InsertionOrderedLinkedSet.this.remove(this.elements[this.last]);
            this.last = -1;
         }
      }
   }
}

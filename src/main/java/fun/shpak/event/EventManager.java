package fun.shpak.event;

import fun.shpak.util.system.ClientLogger;
import fun.shpak.event.CancellableEvent;
import java.lang.invoke.CallSite;
import java.lang.invoke.LambdaMetafactory;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.MethodHandles.Lookup;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class EventManager {
   public static final ConcurrentHashMap<Class<?>, Object> LISTENERS_MAP = new ConcurrentHashMap<>();
   public static final ConcurrentHashMap<Class<? extends fun.shpak.event.CancellableEvent>, EventManager.EventListener[]> EVENT_LISTENERS = new ConcurrentHashMap<>();
   public static final ConcurrentHashMap<String, Long> SLOW_HANDLER_CACHE = new ConcurrentHashMap<>();
   public static final ConcurrentHashMap<String, Long> SLOW_EVENT_CACHE = new ConcurrentHashMap<>();
   public static final EventManager.EventListener[] EMPTY_LISTENERS = new EventManager.EventListener[0];
   public static final boolean PERF_DEBUG = Boolean.parseBoolean(System.getProperty("shpak.perf.debug", "false"));
   public static final long HANDLER_MS_THRESHOLD = Long.getLong("shpak.perf.handlerMs", 8L) * 1000000L;
   public static final long EVENT_MS_THRESHOLD = Long.getLong("shpak.perf.eventMs", 18L) * 1000000L;
   public static final long COOLDOWN_MS_THRESHOLD = Long.getLong("shpak.perf.cooldownMs", 1000L) * 1000000L;
   public static volatile boolean NEEDS_REBUILD = true;

   public static boolean hasListeners(Class<? extends fun.shpak.event.CancellableEvent> type) {
      if (NEEDS_REBUILD) {
         rebuildListeners();
      }

      EventManager.EventListener[] listeners = EVENT_LISTENERS.get(type);
      return listeners != null && listeners.length > 0;
   }

   public static synchronized void rebuildListeners() {
      if (NEEDS_REBUILD) {
         ConcurrentHashMap<Class<? extends fun.shpak.event.CancellableEvent>, List<EventManager.EventListener>> concurrentHashMap = new ConcurrentHashMap<>();

         for (Object listener : LISTENERS_MAP.values()) {
            for (Method method : listener.getClass().getDeclaredMethods()) {
               if (method.isAnnotationPresent(EventHandler.class)) {
                  Class[] parameterTypes = method.getParameterTypes();
                  if (parameterTypes.length == 1 && fun.shpak.event.CancellableEvent.class.isAssignableFrom(parameterTypes[0])) {
                     Class type = parameterTypes[0];
                     Consumer callSite = createInvoker(listener, method, type);
                     if (callSite != null) {
                        concurrentHashMap.computeIfAbsent(type, inputType -> new ArrayList<>())
                           .add(new EventManager.EventListener(listener, listener.getClass(), method.getName(), method.getAnnotation(EventHandler.class).priority(), callSite));
                     }
                  }
               }
            }
         }

         EVENT_LISTENERS.clear();

         for (Entry<Class<? extends fun.shpak.event.CancellableEvent>, List<EventManager.EventListener>> entry : concurrentHashMap.entrySet()) {
            List<EventManager.EventListener> value = entry.getValue();
            value.sort((event, inputEvent) -> {
               int result = Integer.compare(inputEvent.priority, event.priority);
               if (result != 0) {
                  return result;
               }

               int name = event.listenerClass.getName().compareTo(inputEvent.listenerClass.getName());
               return name != 0 ? name : event.methodName.compareTo(inputEvent.methodName);
            });
            EVENT_LISTENERS.put((Class<? extends fun.shpak.event.CancellableEvent>)entry.getKey(), value.toArray(EMPTY_LISTENERS));
         }

         NEEDS_REBUILD = false;
      }
   }

   public static void unregister(Object object) {
      LISTENERS_MAP.remove(object.getClass());
      NEEDS_REBUILD = true;
   }

   public static void logSlowEvent(fun.shpak.event.CancellableEvent event, long timestamp, int index) {
      String classValue = event.getClass().getSimpleName();
      String text = "event:" + classValue;
      if (checkCooldown(SLOW_EVENT_CACHE, text)) {
         ClientLogger.logError(String.format(Locale.ROOT, "[PerfDebug] Медленное событие: %s заняло %.2f мс на %d обработчиков", classValue, timestamp / 1000000.0, index));
      }
   }

   public static void logSlowHandler(fun.shpak.event.CancellableEvent event, EventManager.EventListener inputEvent, long timestamp) {
      String simpleName = inputEvent.listenerClass.getSimpleName();
      String classValue = event.getClass().getSimpleName();
      String text = "handler:" + classValue + ":" + simpleName + "#" + inputEvent.methodName;
      if (checkCooldown(SLOW_HANDLER_CACHE, text)) {
         ClientLogger.logError(
            String.format(Locale.ROOT, "[PerfDebug] Медленный обработчик: %s -> %s#%s занял %.2f мс", classValue, simpleName, inputEvent.methodName, timestamp / 1000000.0)
         );
      }
   }

   public static boolean checkCooldown(ConcurrentHashMap<String, Long> concurrentHashMap, String text) {
      long currentTimeNanos = System.nanoTime();
      Long longValue = (Long)concurrentHashMap.get(text);
      if (longValue != null && currentTimeNanos - longValue < COOLDOWN_MS_THRESHOLD) {
         return false;
      }

      concurrentHashMap.put(text, currentTimeNanos);
      return true;
   }

   public static void register(Object object) {
      LISTENERS_MAP.putIfAbsent(object.getClass(), object);
      NEEDS_REBUILD = true;
   }

   public static void clear() {
      LISTENERS_MAP.clear();
      EVENT_LISTENERS.clear();
      NEEDS_REBUILD = false;
   }

   public static Consumer<fun.shpak.event.CancellableEvent> createInvoker(Object object, Method method, Class<? extends fun.shpak.event.CancellableEvent> type) {
      try {
         Lookup classValue = MethodHandles.privateLookupIn(object.getClass(), MethodHandles.lookup());
         MethodHandle methodHandle = classValue.unreflect(method);

         try {
            CallSite computedClassValue = LambdaMetafactory.metafactory(
               classValue,
               "accept",
               MethodType.methodType(Consumer.class, object.getClass()),
               MethodType.methodType(void.class, Object.class),
               methodHandle,
               MethodType.methodType(void.class, type)
            );
            return (Consumer)computedClassValue.getTarget().invoke((Object)object);
         } catch (Throwable exception) {
            MethodHandle computedMethodHandle = methodHandle.bindTo(object).asType(MethodType.methodType(void.class, fun.shpak.event.CancellableEvent.class));
            return event -> {
               try {
                  computedMethodHandle.invokeExact((fun.shpak.event.CancellableEvent)event);
               } catch (RuntimeException | Error firstException) {
                  throw firstException;
               } catch (Throwable secondException) {
                  throw new RuntimeException("Event handler failed", secondException);
               }
            };
         }
      } catch (Throwable thirdException) {
         try {
            method.setAccessible(true);
         } catch (Throwable fourthException) {
            return null;
         }

         return inputEvent -> {
            try {
               method.invoke(object, inputEvent);
            } catch (IllegalAccessException | InvocationTargetException fifthException) {
               throw new RuntimeException("Event handler failed", fifthException);
            }
         };
      }
   }

   public static void call(fun.shpak.event.CancellableEvent event) throws IllegalAccessException, InvocationTargetException, InstantiationException {
      long currentTimeNanos = PERF_DEBUG ? System.nanoTime() : 0L;
      if (NEEDS_REBUILD) {
         rebuildListeners();
      }

      EventManager.EventListener[] classValue = EVENT_LISTENERS.get(event.getClass());
      if (classValue != null && classValue.length != 0) {
         for (EventManager.EventListener firstEvent : classValue) {
            if (LISTENERS_MAP.containsKey(firstEvent.listenerClass)) {
               long computedCurrentTimeNanos = PERF_DEBUG ? System.nanoTime() : 0L;

               try {
                  firstEvent.callSite.accept(event);
               } finally {
                  if (PERF_DEBUG) {
                     long firstCurrentTimeNanos = System.nanoTime() - computedCurrentTimeNanos;
                     if (firstCurrentTimeNanos >= HANDLER_MS_THRESHOLD) {
                        logSlowHandler(event, firstEvent, firstCurrentTimeNanos);
                     }
                  }
               }
            }
         }

         if (PERF_DEBUG) {
            long secondCurrentTimeNanos = System.nanoTime() - currentTimeNanos;
            if (secondCurrentTimeNanos >= EVENT_MS_THRESHOLD) {
               logSlowEvent(event, secondCurrentTimeNanos, classValue.length);
            }
         }
      }
   }

   public record EventListener(Object listener, Class<?> listenerClass, String methodName, int priority, Consumer<fun.shpak.event.CancellableEvent> callSite) {
   }
}

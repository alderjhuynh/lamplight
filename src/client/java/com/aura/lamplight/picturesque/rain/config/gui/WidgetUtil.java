package com.aura.lamplight.picturesque.rain.config.gui;

import java.awt.Color;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.ParameterizedType;
import java.net.URI;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.components.CycleButton.Builder;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import com.aura.lamplight.picturesque.rain.ParticleLoader;
import com.aura.lamplight.picturesque.rain.ParticleRain;
import com.aura.lamplight.picturesque.rain.VersionUtil;

public class WidgetUtil {
   public static final int BUTTON_WIDTH = 150;
   public static final int BIG_BUTTON_WIDTH = 310;
   public static final int BUTTON_HEIGHT = 20;

   public static LabelWidget getLabel(Component message) {
      return new LabelWidget(310, 20, message);
   }

   public static LabelWidget getOptionLabel(Component message) {
      return new LabelWidget(150, 20, message).alignRight();
   }

   public static AbstractWidget getBool(String name, boolean initialValue, Consumer<Boolean> onValueChange, Function<Object, Component> valueFormatter) {
      return new Builder(valueFormatter, () -> initialValue)
         .withValues(new Object[]{initialValue, !initialValue})
         .create(0, 0, 310, 20, Component.translatable(name), (widget, value) -> onValueChange.accept((Boolean)value));
   }

   public static AbstractWidget getBool(String name, boolean initialValue, Consumer<Boolean> onValueChange) {
      return getBool(
         name,
         initialValue,
         onValueChange,
         value -> (Boolean)value
            ? CommonComponents.OPTION_ON.copy().withStyle(ChatFormatting.GREEN)
            : CommonComponents.OPTION_OFF.copy().withStyle(ChatFormatting.RED)
      );
   }

   public static AbstractWidget getEnum(String name, boolean displayOnlyValue, Object initialValue, Consumer<Object> onValueChange) {
      Object[] values = initialValue.getClass().getEnumConstants();
      if (values == null) {
         values = initialValue.getClass().getEnclosingClass().getEnumConstants();
      }

      Builder<Object> builder = new Builder(value -> {
         String className = value.getClass().getSimpleName();
         if (className.isEmpty()) {
            className = value.getClass().getEnclosingClass().getSimpleName();
         }

         return Component.translatable("lamplight.rain." + className + "." + value);
      }, () -> initialValue).withValues(values);
      if (displayOnlyValue) {
         builder.displayOnlyValue();
      }

      return builder.create(0, 0, 310, 20, Component.translatable(name), (widget, value) -> onValueChange.accept(value));
   }

   public static AbstractWidget getFloat(
      int width, int x, String name, float initialValue, Consumer<Float> onValueChange, Function<Object, Component> valueFormatter
   ) {
      DecimalFormat df = new DecimalFormat();
      df.setDecimalFormatSymbols(DecimalFormatSymbols.getInstance(Locale.ROOT));
      df.setMaximumFractionDigits(3);
      InputWidget inputWidget = new InputWidget(width, x, df.format(initialValue), string -> onValueChange.accept(Float.valueOf(string)), valueFormatter);
      inputWidget.setFilter(InputWidget.NON_FLOAT);
      inputWidget.setMessage(Component.translatable(name));
      return inputWidget;
   }

   public static AbstractWidget getInt(
      int width, int x, String name, int initialValue, Consumer<Integer> onValueChange, Function<Object, Component> valueFormatter
   ) {
      InputWidget inputWidget = new InputWidget(width, x, String.valueOf(initialValue), string -> onValueChange.accept(Integer.valueOf(string)), valueFormatter);
      inputWidget.setFilter(InputWidget.NON_INTEGER);
      inputWidget.setMessage(Component.translatable(name));
      return inputWidget;
   }

   public static AbstractWidget getString(
      int width, int x, String name, String initialValue, Consumer<String> onValueChange, Function<Object, Component> valueFormatter
   ) {
      InputWidget inputWidget = new InputWidget(width, x, String.valueOf(initialValue), onValueChange, valueFormatter);
      inputWidget.setFilter(InputWidget.NON_PATH);
      inputWidget.setMessage(Component.translatable(name));
      return inputWidget;
   }

   public static AbstractWidget getButton(Component name, OnPress onPress) {
      return Button.builder(name, onPress).bounds(0, 0, 310, 20).build();
   }

   public static AbstractWidget getRemoveButton(OnPress onPress) {
      AbstractWidget removeButton = getButton(Component.literal("❌").withStyle(ChatFormatting.RED), onPress);
      removeButton.setWidth(20);
      ((AbstractWidgetAccess)removeButton).rain$setOffset(290);
      return removeButton;
   }

   public static AbstractWidget getSlider(
      final String name,
      float initialValue,
      final Consumer<Float> onValueChange,
      final float min,
      final float max,
      final float step,
      final Function<Object, Component> valueFormatter
   ) {
      return new AbstractSliderButton(
         0, 0, 310, 20, Component.translatable(name).append(": ").append(valueFormatter.apply(initialValue)), Mth.lerp(initialValue, min, max)
      ) {
         protected void updateMessage() {
            this.setMessage(Component.translatable(name).append(": ").append(valueFormatter.apply(this.value)));
         }

         protected void applyValue() {
            onValueChange.accept((float)Math.round(Mth.lerp(this.value, min, max) / step) * step);
         }
      };
   }

   public static AbstractWidget[] getHexColor(String name, Object initialValue, Consumer<Object> onValueChange, Function<Object, Component> valueFormatter) {
      String value = ParticleLoader.ColorTypeAdapter.getString((Color)initialValue);
      Consumer<String> onChange = string -> {
         Color color = ParticleLoader.ColorTypeAdapter.getColor(string);
         onValueChange.accept(color);
      };
      InputWidget input = (InputWidget)getString(150, 158, name, value, onChange, valueFormatter);
      input.setFilter(InputWidget.NON_HEX);
      return new AbstractWidget[]{getOptionLabel(Component.translatable(name).append(":")), input};
   }

   public static void addOptionWidgets(ConfigScreen screen) {
      if (screen.config instanceof List) {
         addListOptions(screen, (List)screen.config, screen.configGenericType);
      } else {
         Field[] fields = screen.config.getClass().getFields();

         for (Field field : fields) {
            if (!field.isAnnotationPresent(Annotations.NoGUI.class)) {
               if (field.isAnnotationPresent(Annotations.OnlyVisibleIf.class)) {
                  Annotations.OnlyVisibleIf annotation = field.getAnnotation(Annotations.OnlyVisibleIf.class);

                  try {
                     Function<Object, Boolean> function = (Function<Object, Boolean>)annotation.value().getConstructors()[0].newInstance();
                     boolean optionIsVisible = function.apply(screen.config);
                     if (!optionIsVisible) {
                        continue;
                     }
                  } catch (InvocationTargetException | IllegalAccessException | InstantiationException e) {
                     throw new RuntimeException(e);
                  }
               }

               if (field.isAnnotationPresent(Annotations.Label.class)) {
                  AbstractWidget[] widgets = new AbstractWidget[]{getLabel(Component.translatable(field.getAnnotation(Annotations.Label.class).key()))};
                  screen.addRow(widgets);
               }

               String name = "lamplight.rain." + field.getName();
               field.setAccessible(true);
               Class<?> type = field.getType();

               Object defaultValue;
               Object currentValue;
               try {
                  currentValue = field.get(screen.config);
                  defaultValue = field.get(screen.configDefault);
               } catch (IllegalAccessException e) {
                  throw new RuntimeException(e);
               }

               Consumer onValueChange = value -> setConfigField(screen.config, field, value);
               Function<Object, Component> valueFormatter = getValueFormatter(field);
               if (type.equals(ArrayList.class)) {
                  Class<?> listType = (Class<?>)((ParameterizedType)field.getGenericType()).getActualTypeArguments()[0];
                  if (field.isAnnotationPresent(Annotations.NoSubMenu.class)) {
                     addListOptions(screen, (List)currentValue, listType);
                  } else {
                     screen.addRow(
                        getButton(
                           Component.translatable(name),
                           bttn -> Minecraft.getInstance()
                              .gui
                              .setScreen(new ConfigScreen(screen.getFreshScreen(), currentValue, defaultValue, listType, Component.translatable(name)))
                        )
                     );
                  }
               } else {
                  AbstractWidget[] widgets = getRowWidgets(screen, field, name, currentValue, defaultValue, onValueChange, valueFormatter, type);

                  for (AbstractWidget widget : widgets) {
                     widget.setTooltip(Tooltip.create(Component.translatableWithFallback(name + ".description", "")));
                  }

                  screen.addRow(widgets);
               }
            }
         }
      }
   }

   private static Function<Object, Component> getValueFormatter(Field field) {
      if (!field.isAnnotationPresent(Annotations.Format.class)) {
         return value -> Component.literal(value.toString());
      }

      Annotations.Format format = field.getAnnotation(Annotations.Format.class);

      try {
         return (Function<Object, Component>)format.value().getConstructors()[0].newInstance();
      } catch (InstantiationException | IllegalAccessException | InvocationTargetException e) {
         throw new RuntimeException(e);
      }
   }

   private static <T> void setConfigField(Object config, Field field, T value) {
      try {
         Object oldValue = field.get(config);
         field.set(config, value);
         if (oldValue != value && field.isAnnotationPresent(Annotations.OnChange.class)) {
            Annotations.OnChange onChange = field.getAnnotation(Annotations.OnChange.class);
            ((Runnable)onChange.value().getConstructors()[0].newInstance()).run();
         }
      } catch (IllegalAccessException | InvocationTargetException | InstantiationException e) {
         throw new RuntimeException(e);
      }
   }

   private static AbstractWidget[] getRowWidgets(
      ConfigScreen screen,
      Field field,
      String name,
      Object currentValue,
      Object defaultValue,
      Consumer onValueChange,
      Function<Object, Component> valueFormatter,
      Class<?> type
   ) {
      if (field.isAnnotationPresent(Annotations.Slider.class)) {
         Annotations.Slider slider = field.getAnnotation(Annotations.Slider.class);
         return new AbstractWidget[]{getSlider(name, (Float)currentValue, onValueChange, slider.min(), slider.max(), slider.step(), valueFormatter)};
      }

      if (!type.equals(boolean.class) && !type.equals(Boolean.class)) {
         if (type.equals(float.class) || type.equals(Float.class)) {
            return new AbstractWidget[]{
               getOptionLabel(Component.translatable(name).append(":")), getFloat(150, 158, "", (Float)currentValue, onValueChange, valueFormatter)
            };
         }

         if (type.equals(int.class) || type.equals(Integer.class)) {
            return new AbstractWidget[]{
               getOptionLabel(Component.translatable(name).append(":")), getInt(150, 158, name, (Integer)currentValue, onValueChange, valueFormatter)
            };
         }

         if (type.equals(String.class)) {
            return new AbstractWidget[]{
               getOptionLabel(Component.translatable(name).append(":")), getString(150, 158, name, (String)currentValue, onValueChange, valueFormatter)
            };
         }

         if (type.isEnum()) {
            return new AbstractWidget[]{getEnum(name, false, currentValue, onValueChange)};
         }

         if (type.equals(URI.class)) {
            return new AbstractWidget[]{getButton(Component.translatable(name), bttn -> Minecraft.getInstance().gui.setScreen(new ConfirmLinkScreen(result -> {
               if (result) {
                  VersionUtil.openUri((URI)currentValue);
               }

               Minecraft.getInstance().gui.setScreen(screen);
            }, currentValue.toString(), true)))};
         }

         if (type.equals(Color.class)) {
            return getHexColor(name, currentValue, onValueChange, valueFormatter);
         }

         if (type.getFields().length > 0) {
            return new AbstractWidget[]{
               getButton(
                  Component.translatable(name),
                  bttn -> Minecraft.getInstance().gui.setScreen(new ConfigScreen(screen, currentValue, defaultValue, Component.translatable(name)))
               )
            };
         }

         ParticleRain.LOGGER.error("Unable to create option for field {}", field.getName());
         return new AbstractWidget[]{getLabel(Component.literal("Unable to create option for field " + field.getName()))};
      } else if (field.isAnnotationPresent(Annotations.BooleanFormat.class)) {
         Annotations.BooleanFormat format = field.getAnnotation(Annotations.BooleanFormat.class);
         Component t = Component.translatable("lamplight.rain." + format.t());
         Component f = Component.translatable("lamplight.rain." + format.f());
         valueFormatter = value -> (Boolean)value ? t : f;
         return new AbstractWidget[]{getBool(name, (Boolean)currentValue, onValueChange, valueFormatter)};
      } else {
         return new AbstractWidget[]{getBool(name, (Boolean)currentValue, onValueChange)};
      }
   }

   private static <E> void addListOptions(ConfigScreen screen, List<E> list, Class<?> listEntryType) {
      if (list.isEmpty()) {
         screen.addRow(getLabel(Component.translatable("mco.configure.world.slot.empty")));
      }

      for (int i = 0; i < list.size(); i++) {
         Object entry = list.get(i);
         int index = i;
         Consumer<Object> onValueChange = value -> list.set(index, (E)value);
         AbstractWidget listEntryWidget = getListEntryWidget(listEntryType, String.valueOf(index + 1), entry, onValueChange);
         AbstractWidget removeButton = getRemoveButton(bttn -> {
            list.remove(index);
            screen.refresh();
         });
         listEntryWidget.setWidth(288);
         screen.addRow(listEntryWidget, removeButton);
      }

      MutableComponent addButtonText = Component.translatable("lamplight.rain.addNew");
      AbstractWidget addButton = getButton(addButtonText, bttn -> {
         list.add((E)getNewValue(listEntryType));
         screen.refresh();
      });
      if (!(list instanceof ArrayList)) {
         addButton.active = false;
      }

      screen.addRow(addButton);
   }

   private static AbstractWidget getListEntryWidget(Class<?> type, String name, Object entry, Consumer onValueChange) {
      if (type.equals(String.class)) {
         return getString(310, 0, name, (String)entry, onValueChange, value -> Component.literal(value.toString()));
      } else {
         return (AbstractWidget)(type.isEnum()
            ? getEnum(name, true, entry, onValueChange)
            : getLabel(Component.literal(type.getSimpleName() + " unimplemented")));
      }
   }

   private static Object getNewValue(Class<?> type) {
      if (type.isEnum()) {
         return type.getEnumConstants()[0];
      }

      try {
         return type.newInstance();
      } catch (InstantiationException | IllegalAccessException e) {
         ParticleRain.LOGGER.error("Couldn't get new value for: {}", type.getSimpleName());
         throw new RuntimeException(e);
      }
   }
}

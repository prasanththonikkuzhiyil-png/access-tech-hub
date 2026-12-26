package io.github.aaron_gh.sandfly.utils.output;

import static com.google.common.primitives.Ints.indexOf;

import android.annotation.TargetApi;
import android.os.Build.VERSION_CODES;
import android.os.VibrationEffect;
import android.os.VibrationEffect.Composition;
import android.os.Vibrator;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import io.github.aaron_gh.sandfly.utils.BuildVersionUtils;
import io.github.aaron_gh.sandfly.utils.IntPredicate;
import io.github.aaron_gh.sandfly.libraries.utils.log.LogUtils;
import com.google.common.base.Function;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

/**
 * Handles parsing a resource array defining a haptic pattern.
 *
 * <p>Each array contains up to three definitions: a "fallback" haptic using createWaveform(), an
 * optional "amplitude" haptic using createWaveform() with amplitudes, and a "premium" haptic using
 * VibrationEffect.Composition.
 *
 * <p>The Vibration type setting ({@link #setType}) can rule out the premium haptic, or both the
 * premium and the amplitude haptic.
 *
 * <p>The fallback comes first. The amplitude haptic follows a sentinel value of -9998, and the
 * premium follows a sentinel value of -9999. If there is no sentinel, the array is assumed to be a
 * fallback only.
 *
 * <p>The fallback array uses the same array format passed to {@link
 * VibrationEffect#createWaveform(long[], int)}: alternating off and on times in ms, starting with
 * off.
 *
 * <p>The amplitude array is pairs of a time in ms and an amplitude from 0 (off) to 255, for devices
 * that can vary the strength of a vibration but cannot play the premium haptic.
 *
 * <p>The premium array consists of three elements per entry:
 *
 * <p>
 *
 * <ol>
 *   <li>Primitive ID constant See {@link android.os.VibrationEffect.Composition#addPrimitive(int)}
 *   <li>Scale (between 0-255)
 *   <li>delay (in ms)
 * </ol>
 */
public class HapticPatternParser {
  private static final String TAG = "HapticPatternParser";

  private static final int SENTINEL_SEPARATOR = -9999;
  private static final int AMPLITUDE_SEPARATOR = -9998;
  private static final float SCALE_MAX = 255f;
  /** The Vibration strength setting that plays a pattern at its own strength. */
  public static final int SETTING_AT_FULL_STRENGTH = 50;
  /** The most the pulses of a pattern are stretched, so a strong setting stays crisp. */
  private static final float MAX_STRETCH = 1.5f;

  private final Function<long[], VibrationEffect> waveformCreator;
  private final @Nullable BiFunction<long[], int[], VibrationEffect> amplitudeWaveformCreator;
  private final IntPredicate isPrimitiveSupported;
  private float strength = 1f;
  private boolean playsPrimitives = true;
  private boolean playsAmplitudes = true;

  /** Vibration type: primitives where the vibrator has them. Also the default. */
  public static final String TYPE_EFFECTS = "effects";

  /** Vibration type: the amplitude form, never primitives. */
  public static final String TYPE_PULSES = "pulses";

  /** Vibration type: on and off times only. */
  public static final String TYPE_ON_OFF = "on_off";

  /** The primitives SandFly's own patterns use. */
  private static final int[] PATTERN_PRIMITIVES = {
    Composition.PRIMITIVE_CLICK,
    Composition.PRIMITIVE_QUICK_RISE,
    Composition.PRIMITIVE_SLOW_RISE,
    Composition.PRIMITIVE_QUICK_FALL,
    Composition.PRIMITIVE_TICK,
  };

  /** Creates a new parser, using the given vibrator to determine compatibility. */
  public HapticPatternParser(Vibrator vibrator) {
    this(
        pattern -> VibrationEffect.createWaveform(pattern, /* repeat= */ -1),
        vibrator.hasAmplitudeControl()
            ? (timings, amplitudes) ->
                VibrationEffect.createWaveform(timings, amplitudes, /* repeat= */ -1)
            : null,
        vibrator::areAllPrimitivesSupported);
  }

  @VisibleForTesting
  public HapticPatternParser(
      Function<long[], VibrationEffect> waveformCreator, IntPredicate isPrimitiveSupported) {
    this(waveformCreator, /* amplitudeWaveformCreator= */ null, isPrimitiveSupported);
  }

  /**
   * @param amplitudeWaveformCreator creates a waveform from times and amplitudes, or null if the
   *     device cannot vary the strength of a vibration
   */
  @VisibleForTesting
  public HapticPatternParser(
      Function<long[], VibrationEffect> waveformCreator,
      @Nullable BiFunction<long[], int[], VibrationEffect> amplitudeWaveformCreator,
      IntPredicate isPrimitiveSupported) {
    this.waveformCreator = waveformCreator;
    this.amplitudeWaveformCreator = amplitudeWaveformCreator;
    this.isPrimitiveSupported = isPrimitiveSupported;
  }

  /** The strongest strength {@link #setStrength} takes, twice the strength in the pattern. */
  public static final float MAX_STRENGTH = 2f;

  /**
   * The strength for a Vibration strength setting: {@link #SETTING_AT_FULL_STRENGTH} plays a pattern
   * as it is, half of it is half strength, and twice it is {@link #MAX_STRENGTH}.
   */
  public static float strengthFromSetting(int setting) {
    return Math.max(0f, Math.min(MAX_STRENGTH, setting / (float) SETTING_AT_FULL_STRENGTH));
  }

  /**
   * Sets how strong vibrations are, from 0 to {@link #MAX_STRENGTH} of their strength in the
   * pattern. Below 1, plain on and off patterns play at that share of full strength on vibrators
   * that can vary it. Above 1, amplitudes rise to at most full strength and the pulses of the
   * amplitude form last that much longer.
   */
  public void setStrength(float strength) {
    this.strength = Math.max(0f, Math.min(MAX_STRENGTH, strength));
  }

  /**
   * Sets the Vibration type: {@link #TYPE_EFFECTS} (or null), {@link #TYPE_PULSES} or {@link
   * #TYPE_ON_OFF}. A pattern without the form for the type plays the next simpler form it has.
   */
  public void setType(@Nullable String type) {
    playsPrimitives = !TYPE_PULSES.equals(type) && !TYPE_ON_OFF.equals(type);
    playsAmplitudes = !TYPE_ON_OFF.equals(type);
  }

  /**
   * The Vibration types [vibrator] can play, most detailed first. A vibrator that supports any of the
   * primitives the patterns use can play the composed form; a pattern whose own primitive is
   * unsupported plays the next simpler form it has.
   */
  public static List<String> availableTypes(@Nullable Vibrator vibrator) {
    List<String> types = new ArrayList<>();
    if (vibrator == null || !vibrator.hasVibrator()) {
      return types;
    }
    if (BuildVersionUtils.isAtLeastR() && hasPatternPrimitives(vibrator)) {
      types.add(TYPE_EFFECTS);
    }
    if (vibrator.hasAmplitudeControl()) {
      types.add(TYPE_PULSES);
    }
    types.add(TYPE_ON_OFF);
    return types;
  }

  /**
   * Whether any primitive of the composed form is below full scale, so that a stronger strength
   * raises it. A pattern whose primitives are all at full scale has nothing left to raise.
   */
  @TargetApi(VERSION_CODES.R)
  private boolean hasStrengthLeft(int[] pattern, int start) {
    for (int i = start; i + 1 < pattern.length; i += 3) {
      if (pattern[i + 1] < SCALE_MAX) {
        return true;
      }
    }
    return false;
  }

  /** Whether the vibrator can play any of the primitives the patterns use. */
  @TargetApi(VERSION_CODES.R)
  private static boolean hasPatternPrimitives(Vibrator vibrator) {
    // arePrimitivesSupported answers one flag for each primitive it is given.
    for (boolean supported : vibrator.arePrimitivesSupported(PATTERN_PRIMITIVES)) {
      if (supported) {
        return true;
      }
    }
    return false;
  }

  /**
   * Parses the given pattern definition and returns an appropriate effect depending on the device
   * capabilities.
   *
   * <p>See the {@link HapticPatternParser} class docs for the definition spec.
   */
  public VibrationEffect parse(int[] pattern) {
    int splitIndex = indexOf(pattern, SENTINEL_SEPARATOR);
    // A composed effect goes on getting stronger until its primitives reach full strength, so a
    // pattern with room left keeps it. A pattern already at full scale cannot get stronger, so it
    // plays a waveform instead: the amplitude form where the vibrator can vary its strength, and
    // otherwise its on and off times with longer pulses.
    if (playsPrimitives
        && splitIndex >= 0
        && BuildVersionUtils.isAtLeastR()
        && (strength <= 1f || hasStrengthLeft(pattern, splitIndex + 1))) {
      @Nullable VibrationEffect effect = parseComposition(pattern, splitIndex + 1);
      if (effect == null) {
        LogUtils.v(TAG, "Haptic primitive unsupported on this device");
      } else {
        return effect;
      }
    }

    int fallbackEnd = splitIndex >= 0 ? splitIndex : pattern.length;
    int amplitudeIndex = indexOf(pattern, AMPLITUDE_SEPARATOR);
    if (amplitudeIndex >= 0 && amplitudeIndex < fallbackEnd) {
      if (playsAmplitudes && amplitudeWaveformCreator != null) {
        return parseAmplitudes(pattern, amplitudeIndex + 1, fallbackEnd);
      }
      fallbackEnd = amplitudeIndex;
    }

    return parseFallback(pattern, fallbackEnd);
  }

  /**
   * Convert the pattern into a VibrationEffect or return null if this device is unable to handle
   * any of the primitives found in the pattern.
   */
  @TargetApi(VERSION_CODES.R)
  @Nullable
  private VibrationEffect parseComposition(int[] pattern, int splitIndex) {
    Composition effect = VibrationEffect.startComposition();
    for (int i = splitIndex; i < pattern.length; i += 3) {
      int primitive = pattern[i];
      if (!isPrimitiveSupported.test(primitive)) {
        return null;
      }

      effect.addPrimitive(
          primitive, Math.min(1f, (float) pattern[i + 1] / SCALE_MAX * strength), pattern[i + 2]);
    }

    return effect.compose();
  }

  private VibrationEffect parseAmplitudes(int[] pattern, int start, int end) {
    int count = (end - start) / 2;
    long[] timings = new long[count];
    int[] amplitudes = new int[count];
    for (int i = 0; i < count; i++) {
      int amplitude = pattern[start + 2 * i + 1];
      timings[i] =
          strength > 1f && amplitude > 0
              ? Math.round(pattern[start + 2 * i] * stretch())
              : pattern[start + 2 * i];
      amplitudes[i] = scaled(amplitude);
    }
    return amplitudeWaveformCreator.apply(timings, amplitudes);
  }

  /**
   * An amplitude at the strength set, which stays on, however weak, if it was on, and is at most
   * full strength.
   */
  private int scaled(int amplitude) {
    return amplitude <= 0
        ? amplitude
        : Math.max(1, Math.min((int) SCALE_MAX, Math.round(amplitude * strength)));
  }

  private VibrationEffect parseFallback(int[] patternDefinition, int patternLength) {
    final long[] pattern = new long[patternLength];
    for (int i = 0; i < patternLength; i++) {
      pattern[i] = patternDefinition[i];
    }

    if (strength != 1f && amplitudeWaveformCreator != null) {
      // The pattern alternates off and on times, starting with off.
      int[] amplitudes = new int[patternLength];
      for (int i = 1; i < patternLength; i += 2) {
        amplitudes[i] = scaled((int) SCALE_MAX);
      }
      return amplitudeWaveformCreator.apply(stretched(pattern), amplitudes);
    }
    if (strength > 1f) {
      // Every vibrator can play a waveform, so above full the pulses are longer even where the
      // vibrator cannot vary its strength.
      return waveformCreator.apply(stretched(pattern));
    }
    return waveformCreator.apply(pattern);
  }

  /** How much longer a pulse plays, above full strength, and never more than {@link #MAX_STRETCH}. */
  private float stretch() {
    return Math.min(strength, MAX_STRETCH);
  }

  /** On and off times with the on times stretched, above full strength. */
  private long[] stretched(long[] timings) {
    if (strength <= 1f) {
      return timings;
    }
    long[] stretched = timings.clone();
    for (int i = 1; i < stretched.length; i += 2) {
      stretched[i] = Math.round(stretched[i] * stretch());
    }
    return stretched;
  }
}

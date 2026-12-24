// SPDX-License-Identifier: GPL-3.0-only
// Copyright (C) 2026 YG
package q.diy.media;

/** Starter XML shown in the layout editor when a preset has no saved override. */
final class Templates {
    private Templates() {
    }

    static final String SYSTEM_NORMAL = """
        <ConstraintSet xmlns:android="http://schemas.android.com/apk/res/android" xmlns:app="http://schemas.android.com/apk/res-auto">
          <Constraint android:id="@id/media_bg" android:layout_width="0dp" android:layout_height="0dp" app:layout_constraintBottom_toBottomOf="parent" app:layout_constraintEnd_toEndOf="parent" app:layout_constraintStart_toStartOf="parent" app:layout_constraintTop_toTopOf="parent" />
        </ConstraintSet>
        """;

    static final String NORMAL = """
        <ConstraintSet xmlns:android="http://schemas.android.com/apk/res/android" xmlns:app="http://schemas.android.com/apk/res-auto">
          <Constraint android:id="@id/media_bg" android:layout_width="0dp" android:layout_height="@dimen/qs_media_session_height_expanded" app:layout_constraintBottom_toBottomOf="parent" app:layout_constraintEnd_toEndOf="parent" app:layout_constraintStart_toStartOf="parent" app:layout_constraintTop_toTopOf="parent" />
          <Constraint android:id="@id/album_art" android:layout_width="@dimen/album_art_width" android:layout_height="@dimen/album_art_width" android:layout_marginTop="@dimen/media_margin_left" android:layout_marginStart="@dimen/media_margin_left" app:layout_constraintEnd_toStartOf="@id/header_title" app:layout_constraintStart_toStartOf="parent" app:layout_constraintTop_toTopOf="parent" />
          <Constraint android:id="@id/media_seamless" android:layout_width="@dimen/media_control_seamless" android:layout_height="@dimen/media_control_seamless" android:layout_marginTop="18dp" android:layout_marginEnd="12dp" app:layout_constraintEnd_toEndOf="parent" app:layout_constraintTop_toTopOf="parent" />
          <Constraint android:id="@id/header_title" android:layout_width="0dp" android:layout_height="wrap_content" android:layout_marginTop="18dp" android:layout_marginStart="@dimen/album_art_margin_right" android:layout_marginEnd="@dimen/media_header_title_margin_end" app:layout_constraintEnd_toStartOf="@id/media_seamless" app:layout_constraintHorizontal_bias="0.0" app:layout_constraintStart_toEndOf="@id/album_art" app:layout_constraintTop_toTopOf="parent" />
          <Constraint android:id="@id/header_artist" android:layout_width="0dp" android:layout_height="wrap_content" android:layout_marginTop="@dimen/header_artist_margin_top" android:layout_marginStart="@dimen/album_art_margin_right" android:layout_marginEnd="@dimen/media_header_title_margin_end" app:layout_constraintEnd_toStartOf="@id/media_seamless" app:layout_constraintHorizontal_bias="0.0" app:layout_constraintStart_toEndOf="@id/album_art" app:layout_constraintTop_toBottomOf="@id/header_title" />
          <Constraint android:id="@id/media_elapsed_time" android:layout_width="@dimen/media_time_width" android:layout_height="wrap_content" android:layout_marginStart="8dp" app:layout_constraintBottom_toBottomOf="@id/media_progress_bar" app:layout_constraintStart_toStartOf="parent" app:layout_constraintTop_toTopOf="@id/media_progress_bar" />
          <Constraint android:id="@id/media_progress_bar" android:layout_width="0dp" android:layout_height="@dimen/media_hyper_seekbar_height" android:layout_marginTop="@dimen/media_progressbar_margin_top" android:layout_marginStart="46dp" android:layout_marginEnd="46dp" app:layout_constraintEnd_toEndOf="parent" app:layout_constraintStart_toStartOf="parent" app:layout_constraintTop_toBottomOf="@id/album_art" />
          <Constraint android:id="@id/media_total_time" android:layout_width="@dimen/media_time_width" android:layout_height="wrap_content" android:layout_marginEnd="8dp" app:layout_constraintBottom_toBottomOf="@id/media_progress_bar" app:layout_constraintEnd_toEndOf="parent" app:layout_constraintTop_toTopOf="@id/media_progress_bar" />
          <Constraint android:id="@id/actions" android:layout_width="fill_parent" android:layout_height="wrap_content" android:layout_marginTop="14dp" app:layout_constraintEnd_toEndOf="parent" app:layout_constraintStart_toStartOf="parent" app:layout_constraintTop_toBottomOf="@id/media_progress_bar" />
          <Constraint android:id="@id/action0" android:layout_width="@dimen/media_action_width" android:layout_height="@dimen/media_action_height" app:layout_constraintBottom_toBottomOf="@id/actions" app:layout_constraintLeft_toLeftOf="@id/actions" app:layout_constraintRight_toLeftOf="@id/action1" app:layout_constraintTop_toTopOf="@id/actions" />
          <Constraint android:id="@id/action1" android:layout_width="@dimen/media_action_width" android:layout_height="@dimen/media_action_height" android:layout_marginEnd="5dp" app:layout_constraintBottom_toBottomOf="@id/action0" app:layout_constraintLeft_toRightOf="@id/action0" app:layout_constraintRight_toLeftOf="@id/action2" app:layout_constraintTop_toTopOf="@id/action0" />
          <Constraint android:id="@id/action2" android:layout_width="@dimen/media_action_width" android:layout_height="@dimen/media_action_height" app:layout_constraintBottom_toBottomOf="@id/action0" app:layout_constraintLeft_toRightOf="@id/action1" app:layout_constraintRight_toLeftOf="@id/action3" app:layout_constraintTop_toTopOf="@id/action0" />
          <Constraint android:id="@id/action3" android:layout_width="@dimen/media_action_width" android:layout_height="@dimen/media_action_height" android:layout_marginStart="5dp" app:layout_constraintBottom_toBottomOf="@id/action0" app:layout_constraintLeft_toRightOf="@id/action2" app:layout_constraintRight_toLeftOf="@id/action4" app:layout_constraintTop_toTopOf="@id/action0" />
          <Constraint android:id="@id/action4" android:layout_width="@dimen/media_action_width" android:layout_height="@dimen/media_action_height" app:layout_constraintBottom_toBottomOf="@id/action0" app:layout_constraintLeft_toRightOf="@id/action3" app:layout_constraintRight_toRightOf="@id/actions" app:layout_constraintTop_toTopOf="@id/action0" />
        </ConstraintSet>
        """;

    static final String ISLAND = """
        <ConstraintSet xmlns:android="http://schemas.android.com/apk/res/android" xmlns:app="http://schemas.android.com/apk/res-auto">
          <Constraint android:id="@id/media_bg_view" android:layout_width="0dp" android:layout_height="0dp" app:layout_constraintBottom_toBottomOf="parent" app:layout_constraintEnd_toEndOf="parent" app:layout_constraintStart_toStartOf="parent" app:layout_constraintTop_toTopOf="parent" />
        </ConstraintSet>
        """;

    static String forPreset(String preset, boolean island) {
        String bundled = Settings.bundledXml(preset, island);
        if (bundled != null && !bundled.isEmpty()) return bundled;
        if (island) return ISLAND;
        if (Settings.SYSTEM.equals(preset)) return SYSTEM_NORMAL;
        return NORMAL;
    }

    /** 完全自定义的默认文档：与内置默认（DefaultPresets）一致。 */
    static String fullXml(boolean island) {
        return Settings.bundledXml(Settings.FULL, island);
    }

    /** Counts {@code <Constraint …/>} elements; {@code <ConstraintSet>} / {@code <ConstraintLayout>} ignore. */
    static int constraintCount(String xml) {
        if (xml == null) return 0;
        int count = 0;
        for (int at = xml.indexOf("<Constraint"); at >= 0; at = xml.indexOf("<Constraint", at + 11)) {
            int end = at + 11;
            if (end >= xml.length()) break;
            char next = xml.charAt(end);
            if (next == ' ' || next == '\t' || next == '\r' || next == '\n' || next == '>'
                    || next == '/') count++;
        }
        return count;
    }
}

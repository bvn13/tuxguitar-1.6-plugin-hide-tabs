package io.github.bvn13.tuxguitar.hidetabs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import org.herac.tuxguitar.app.view.component.tab.Tablature;
import org.herac.tuxguitar.graphics.control.TGLayout;
import org.herac.tuxguitar.graphics.control.TGLayoutHorizontal;
import org.herac.tuxguitar.graphics.control.TGLayoutVertical;
import org.herac.tuxguitar.graphics.control.TGMeasureImpl;
import org.herac.tuxguitar.song.models.TGSong;
import org.herac.tuxguitar.song.models.TGTrack;
import org.herac.tuxguitar.ui.resource.UIPainter;
import org.herac.tuxguitar.ui.resource.UIRectangle;

final class ScoreVisibility {
    private final Set<TGTrack> hidden = Collections.newSetFromMap(new WeakHashMap<>());

    boolean isVisible(TGTrack track) {
        return !hidden.contains(track);
    }

    void setVisible(TGTrack track, boolean visible) {
        if (visible) {
            hidden.remove(track);
        } else {
            hidden.add(track);
        }
    }

    boolean hasHiddenTracks() {
        return !hidden.isEmpty();
    }

    static boolean isFiltered(TGLayout layout) {
        return layout instanceof Horizontal || layout instanceof Vertical;
    }

    TGLayout wrap(Tablature tablature, TGLayout layout) {
        return layout.getMode() == TGLayout.MODE_VERTICAL
            ? new Vertical(tablature, layout.getStyle())
            : new Horizontal(tablature, layout.getStyle());
    }

    private PaintSong selectTracks(TGSong song, int selectedTrack) {
        List<TGTrack> tracks = new ArrayList<>();
        song.getTracks().forEachRemaining(track -> {
            if (isVisible(track) && (selectedTrack < 0 || track.getNumber() == selectedTrack)) {
                tracks.add(track);
            } else {
                // Invalidate coordinates used by the caret, selection and playback overlay.
                track.getMeasures().forEachRemaining(measure -> ((TGMeasureImpl) measure).setOutOfBounds(true));
            }
        });
        return new PaintSong(song, tracks);
    }

    // The stock painters read these two methods. All other layout operations use the original song.
    private static final class PaintSong extends TGSong {
        private final TGSong original;
        private final List<TGTrack> tracks;

        PaintSong(TGSong original, List<TGTrack> tracks) {
            this.original = original;
            this.tracks = tracks;
        }

        @Override
        public Iterator<TGTrack> getTracks() {
            return tracks.iterator();
        }

        @Override
        public int countMeasureHeaders() {
            return original.countMeasureHeaders();
        }
    }

    private final class Horizontal extends TGLayoutHorizontal {
        private PaintSong paintSong;

        Horizontal(Tablature tablature, int style) {
            super(tablature, style);
        }

        @Override
        public TGSong getSong() {
            return paintSong != null ? paintSong : super.getSong();
        }

        @Override
        public void paintSong(UIPainter painter, UIRectangle area, float x, float y) {
            paintSong = selectTracks(super.getSong(), getComponent().getTrackSelection());
            try {
                super.paintSong(painter, area, x, y);
            } finally {
                paintSong = null;
            }
        }
    }

    private final class Vertical extends TGLayoutVertical {
        private PaintSong paintSong;

        Vertical(Tablature tablature, int style) {
            super(tablature, style);
        }

        @Override
        public TGSong getSong() {
            return paintSong != null ? paintSong : super.getSong();
        }

        @Override
        public void paintSong(UIPainter painter, UIRectangle area, float x, float y) {
            paintSong = selectTracks(super.getSong(), getComponent().getTrackSelection());
            try {
                // The stock vertical painter needs a visible track to advance each system.
                if (paintSong.tracks.isEmpty()) {
                    clearTrackPositions();
                    setWidth(0);
                    setHeight(0);
                } else {
                    super.paintSong(painter, area, x, y);
                }
            } finally {
                paintSong = null;
            }
        }
    }
}

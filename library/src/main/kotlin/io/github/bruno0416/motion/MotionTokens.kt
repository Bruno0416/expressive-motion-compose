// SPDX-FileCopyrightText: 2026 Bruno0416
// SPDX-License-Identifier: Apache-2.0

package io.github.bruno0416.motion

import androidx.compose.animation.core.CubicBezierEasing

/**
 * Raw motion values of the design system. Every duration, easing and spring used by the library comes
 * from here; call sites never hard-code numbers.
 *
 * The values follow the Material 3 motion guidance (durations, easings, springs). Each duration has a *reduced* counterpart used when reduced motion is on (see [rememberReducedMotion]).
 */
public object MotionTokens {

    /** Generic durations in milliseconds. */
    public object Duration {
        /** 50 ms: instantaneous feedback. */
        public const val Instant: Int = 50

        /** 150 ms: small, local changes. */
        public const val Short: Int = 150

        /** 300 ms: default for most transitions. */
        public const val Medium: Int = 300

        /** 450 ms: large, emphasised transitions. */
        public const val Long: Int = 450

        /** 600 ms: the longest permitted single transition. */
        public const val Extended: Int = 600

        /**
         * 300 ms: an anchored menu panel opening (opacity and scale, with [Easing.MenuEnter]).
         * See [rememberAnchoredReveal].
         */
        public const val MenuOpen: Int = 300

        /** 250 ms: an anchored menu panel closing (opacity and scale, with [Easing.MenuExit]). */
        public const val MenuClose: Int = 250

        /** 240 ms: the clip reveal of an opening menu panel, from its anchor side ([Easing.MenuStandard]). */
        public const val MenuRevealOpen: Int = 240

        /** 200 ms: the clip reveal of a closing menu panel, back toward its anchor ([Easing.MenuStandard]). */
        public const val MenuRevealClose: Int = 200

        /** 200 ms: corner and colour morph of a menu item (hover, press, selection; [Easing.MenuStandard]). */
        public const val MenuItemMorph: Int = 200

        /**
         * 200 ms: the movement of an element leaving the screen ([MotionRole.Exit], with
         * [Easing.EmphasizedAccelerate]). Exits are shorter than entrances.
         */
        public const val Exit: Int = 200
    }

    /** Durations in milliseconds used instead of [Duration] when reduced motion is on. */
    public object ReducedDuration {
        /** Reduced counterpart of [Duration.Instant] (0 ms). */
        public const val Instant: Int = 0

        /** Reduced counterpart of [Duration.Short] (100 ms). */
        public const val Short: Int = 100

        /** Reduced counterpart of [Duration.Medium] (150 ms). */
        public const val Medium: Int = 150

        /** Reduced counterpart of [Duration.Long] (200 ms). */
        public const val Long: Int = 200

        /** Reduced counterpart of [Duration.Extended] (200 ms). */
        public const val Extended: Int = 200

        /**
         * Reduced counterpart of the menu panel durations ([Duration.MenuOpen], [Duration.MenuClose]):
         * a short fade, without scale or clip reveal (100 ms).
         */
        public const val MenuFade: Int = 100
    }

    /** Nominal durations (milliseconds) of the named, multi-element transitions. */
    public object Transition {
        /** Search bar growing into the search screen. */
        public const val SearchHeroOpen: Int = 350

        /** Search screen collapsing back into the search bar. */
        public const val SearchHeroClose: Int = 300

        /**
         * Image thumbnail growing into a fullscreen view, and back. The name is historical and kept for
         * binary compatibility; it applies to any image hero.
         */
        public const val WallpaperHero: Int = 400

        /**
         * The viewer's single-surface flight between a grid tile and the fullscreen viewer
         * (`SharedImageFlight`): a programmatic open or close, and the remainder after a predictive
         * back gesture is released (which takes the matching fraction of it).
         */
        public const val ViewerFlight: Int = 300

        /**
         * How long a held back gesture may report no progress before the flight assumes the
         * platform will not deliver any (some system gesture handlers only report start, cancel
         * and commit) and plays [GesturePeek] instead.
         */
        public const val GestureProgressTimeout: Int = 100

        /** Duration of the peek toward the target when a back gesture reports no progress. */
        public const val GesturePeek: Int = 140

        /** Progress the peek reaches: a clear preview of the way back, well short of committing. */
        public const val GesturePeekProgress: Float = 0.33f

        /** Total budget of a content reveal stagger. */
        public const val ContentStagger: Int = 160

        /** One full sweep of the skeleton shimmer. */
        public const val ShimmerCycle: Int = 1400

        /** Duration of every hero transition when reduced motion is on (they become crossfades). */
        public const val ReducedHero: Int = 150

        /** First phase of a chained hero transition: the outgoing content fades (K0 to K1). */
        public const val HeroPhaseOne: Int = 150

        /** Second phase of a chained hero transition: the incoming content fades in (K1 to K2). */
        public const val HeroPhaseTwo: Int = 200

        /**
         * Fraction of a menu panel's open (or close) duration during which its content fades in (or
         * out): the items appear early on open and are gone early on close.
         */
        public const val MenuContentFadeFraction: Float = 0.35f
    }

    /** Spring parameters (stiffness and damping ratio). */
    public object Spring {
        /** Stiffness of the responsive spring. */
        public const val ResponsiveStiffness: Float = 1400f

        /** Damping ratio of the responsive spring. */
        public const val ResponsiveDamping: Float = 0.9f

        /** Stiffness of the gentle spring. */
        public const val GentleStiffness: Float = 380f

        /** Damping ratio of the gentle spring. */
        public const val GentleDamping: Float = 0.9f

        /** Stiffness of the expressive spring. */
        public const val ExpressiveStiffness: Float = 700f

        /** Damping ratio of the expressive spring (the only one with a visible overshoot). */
        public const val ExpressiveDamping: Float = 0.75f

        /** Stiffness of the snappy spring. */
        public const val SnappyStiffness: Float = 1600f

        /** Damping ratio of the snappy spring (critically damped). */
        public const val SnappyDamping: Float = 1.0f

        /** Lowest stiffness a spring has under reduced motion (the soft springs become 1400). */
        public const val ReducedMinStiffness: Float = 1400f

        /** Damping ratio every spring uses when reduced motion is on: no overshoot. */
        public const val ReducedDamping: Float = 1.0f

        /** Stiffness of a disclosure indicator (chevron) turning to its open position. */
        public const val DisclosureOpenStiffness: Float = 650f

        /** Damping ratio of a disclosure indicator turning to its open position (barely underdamped). */
        public const val DisclosureOpenDamping: Float = 0.94f

        /** Stiffness of a disclosure indicator turning back to its closed position. */
        public const val DisclosureCloseStiffness: Float = 420f

        /** Damping ratio of a disclosure indicator turning back to its closed position (critically damped). */
        public const val DisclosureCloseDamping: Float = 1.0f

        /** Stiffness of the press role's spatial spring ([MotionRole.Press]): settles in about 105 ms. */
        public const val PressStiffness: Float = 4000f

        /** Damping ratio of the press role's spatial spring (critically damped: a press never bounces). */
        public const val PressDamping: Float = 1.0f

        /** Stiffness of the press role's effects spring (critically damped, about 110 ms). */
        public const val PressEffectsStiffness: Float = 3800f

        /** Stiffness of the spatial role's spring ([MotionRole.Spatial]): settles in about 275 ms. */
        public const val SpatialStiffness: Float = 500f

        /** Damping ratio of the spatial role's spring: a barely visible overshoot (under 1 %). */
        public const val SpatialDamping: Float = 0.85f

        /** Stiffness of the emphasized role's spatial spring ([MotionRole.Emphasized]): about 340 ms. */
        public const val EmphasizedStiffness: Float = 350f

        /** Damping ratio of the emphasized role's spatial spring (overshoot about 1.5 %). */
        public const val EmphasizedDamping: Float = 0.8f

        /** Stiffness of the emphasized role's effects spring (critically damped, about 235 ms). */
        public const val EmphasizedEffectsStiffness: Float = 800f

        /** Stiffness of the playful role's spatial spring ([MotionRole.Playful]). */
        public const val PlayfulStiffness: Float = 500f

        /** Damping ratio of the playful role's spatial spring: the most visible overshoot (about 4.6 %). */
        public const val PlayfulDamping: Float = 0.7f

        /** Stiffness of the gesture role's settle spring ([MotionRole.Gesture]): about 220 ms. */
        public const val GestureStiffness: Float = 800f

        /** Damping ratio of the gesture role's settle spring (overshoot under 1 %). */
        public const val GestureDamping: Float = 0.85f
    }

    /** Easing curves (Material 3 motion). */
    public object Easing {
        /** For elements that stay on screen and move or change. */
        public val Standard: androidx.compose.animation.core.Easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

        /** For elements entering the screen. */
        public val StandardDecelerate: androidx.compose.animation.core.Easing = CubicBezierEasing(0f, 0f, 0f, 1f)

        /** For elements leaving the screen. */
        public val StandardAccelerate: androidx.compose.animation.core.Easing = CubicBezierEasing(0.3f, 0f, 1f, 1f)

        /** For large, expressive movement. */
        public val Emphasized: androidx.compose.animation.core.Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

        /** For large elements entering the screen. */
        public val EmphasizedDecelerate: androidx.compose.animation.core.Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

        /** For large elements leaving the screen. */
        public val EmphasizedAccelerate: androidx.compose.animation.core.Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

        /**
         * A menu panel opening: a fast start that settles softly. Its output stays within 0..1, so an
         * opacity driven by it never overshoots.
         */
        public val MenuEnter: androidx.compose.animation.core.Easing = CubicBezierEasing(0.12f, 0.75f, 0.12f, 1f)

        /** A menu panel closing: a slow start that accelerates away. Output within 0..1. */
        public val MenuExit: androidx.compose.animation.core.Easing = CubicBezierEasing(0.62f, 0f, 0.96f, 0.25f)

        /**
         * Changes that stay inside an open menu (the clip reveal, item corners and colours): a
         * symmetric, pronounced ease-in-out. Output within 0..1.
         */
        public val MenuStandard: androidx.compose.animation.core.Easing = CubicBezierEasing(0.72f, 0f, 0.17f, 1f)
    }

    /** Scale factors used by the interaction helpers. */
    public object Scale {
        /** Scale of a pressed control (see `pressFeedback`). */
        public const val Pressed: Float = 0.96f

        /** Peak scale of a pop (see `popOnChange`). */
        public const val Pop: Float = 1.2f

        /** Scale of the screen while the predictive back gesture is fully progressed. */
        public const val PredictiveBack: Float = 0.9f

        /** Scale of a menu panel when fully closed; it grows to 1 from its anchor edge as it opens. */
        public const val MenuCollapsed: Float = 0.8f
    }

    /** Corner radius, in dp, of the screen while the predictive back gesture is fully progressed. */
    public const val PredictiveBackCornerDp: Float = 28f
}

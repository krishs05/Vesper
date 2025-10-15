<!-- a4bd3753-6834-4b27-b8f1-84faefe5fc26 178f6029-f527-4423-b337-cbe7c6a47a51 -->
# Fix App Icon and Animated Splash Screen

## Problem Analysis

1. **App Icon**: Shows multiple scattered stars instead of the single woven star design
2. **Splash Screen Crash**: SplashActivity references `vesper_star_logo_animated.xml` which uses a simple star, not the woven design
3. **Animation**: Current implementation exists but needs the correct star artwork

## Solution

### 1. Fix App Icon with Exact SVG Woven Star Design

**File**: `app/src/main/res/drawable/ic_vesper_foreground.xml`

Extract the main star paths from the provided SVG and convert to Android vector drawable:

- Path 1 (fill="#C6BEDF"): Main woven star element starting at M251,418
- Path 2 (fill="#CBC3DF"): Supporting star element at M673,440
- Path 3 (fill="#CDC4DF"): Star element at M539,251
- Path 4 (fill="#C6BDE2"): Star element at M568,505
- Path 5 (fill="#C4BCE0"): Star element at M556,572
- Path 6 (fill="#C8C1DD"): Star element at M440,433
- Path 7 (fill="#C1B9E0"): Star element at M559,643

Convert viewport from 1024x1024 to 108x108 (Android adaptive icon size) by scaling all coordinates proportionally.

### 2. Create Woven Star for Splash Animation

**File**: `app/src/main/res/drawable/vesper_star_logo.xml` (base vector)

Create the same woven star design but sized for splash screen (120dp viewport).

**File**: `app/src/main/res/drawable/vesper_star_logo_animated.xml` (animated version)

Update the animated-vector to use the woven star with:

- TrimPath animation to draw the star outline (1600ms)
- Fill alpha animation to fill the star after drawing (400ms)
- Use lavender color (#C6BEDF) instead of current vesper_text color

### 3. Fix Splash Screen Implementation

**File**: `app/src/main/java/com/assistant/SplashActivity.kt`

The current implementation at line 106 references the animated drawable correctly. Verify the animation sequence:

- Lines 76-91: Animation timing is correct
- Line 56-62: Title fade uses missing `showTitle` variable - add it
- Ensure proper color matching with app icon design

**Issue Found**: Line 57 in SplashActivity.kt has incomplete code - missing `targetValue` parameter for `animateFloatAsState`.

Fix line 56-63:

```kotlin
val titleAlpha by animateFloatAsState(
    targetValue = if (showTitle) 1f else 0f,
    animationSpec = tween(
        durationMillis = 600,
        easing = FastOutSlowInEasing
    ),
    label = "titleAlpha"
)
```

### 4. Update Colors for Consistency

**File**: `app/src/main/res/values/colors.xml`

Update vesper_text color to match the star lavender color from SVG:

```xml
<color name="vesper_text">#C6BEDF</color>
```

Update background to match SVG:

```xml
<color name="vesper_background">#1C2230</color>
```

### 5. Remove Incorrect splash_logo.xml

**File**: `app/src/main/res/drawable/splash_logo.xml`

This file was edited by user to show a solid rectangle and is used by the old splash screen system in themes.xml. Since SplashActivity is the actual entry point (AndroidManifest.xml line 36), this file is causing conflicts. Either remove it or update it to match the woven star design.

## Implementation Order

1. Fix SplashActivity.kt crash (missing targetValue parameter)
2. Update colors.xml for consistency
3. Create woven star vector drawable from SVG paths
4. Update ic_vesper_foreground.xml with woven star
5. Update vesper_star_logo.xml with woven star
6. Update vesper_star_logo_animated.xml with woven star animation
7. Clean up splash_logo.xml (remove or update)
8. Test build and verify animations

## Expected Result

- **App Icon**: Single woven 5-pointed star in lavender on dark blue background
- **Splash Animation**: Star logo draws itself (1600ms) → fills → "vesper" fades in → "developed by shwifty" fades in → navigates to MainActivity
- **No Crashes**: All drawables properly defined with correct references

### To-dos

- [ ] Fix SplashActivity.kt crash - add missing targetValue parameter in titleAlpha animation
- [ ] Update colors.xml with correct lavender (#C6BEDF) and background (#1C2230) colors
- [ ] Extract and convert main star paths from SVG to Android vector format with proper scaling
- [ ] Update ic_vesper_foreground.xml with woven star paths from SVG
- [ ] Update vesper_star_logo.xml with woven star design for splash screen
- [ ] Update vesper_star_logo_animated.xml with woven star and proper animation
- [ ] Remove or fix splash_logo.xml to prevent conflicts
- [ ] Build app and verify icon displays correctly and splash animation works without crashes
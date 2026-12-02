# Simple Tiny Garden — Android Game Implementation

Act as a senior Android developer, game designer, and mobile UX specialist. Design and implement a complete, polished Android game called **Simple Tiny Garden**.

## 1. Game Vision

Simple Tiny Garden is a cozy, relaxing, casual gardening game where players plant seeds, water plants, watch them grow, harvest them, and gradually develop their own tiny garden.

The game should be:
- Simple and intuitive.
- Visually charming and satisfying.
- Suitable for children and adults.
- Relaxing rather than competitive.
- Playable in short sessions of 1–5 minutes.
- Fully functional offline.
- Free of unnecessary complexity.

Think of a miniature digital garden that players enjoy returning to throughout the day.

## 2. Technical Stack

Use native Android development with:

- Kotlin.
- Jetpack Compose.
- Material 3.
- Gradle Kotlin DSL.
- Dagger-Hilt for dependency injection.
- Room for persistent game data.
- DataStore for user preferences.
- Kotlin Coroutines and StateFlow.
- ViewModel and unidirectional data flow.
- Clean Architecture principles without overengineering.
- Compose Navigation.
- Java 17 or the appropriate version required by the existing project.

Avoid external game engines, unnecessary dependencies, backend services, and network requirements.

## 3. Core Gameplay

Implement the following gameplay loop:

1. Select an empty garden plot.
2. Choose a seed to plant.
3. Water the plant.
4. Wait for the plant to grow.
5. Harvest the mature plant.
6. Earn coins.
7. Purchase additional seeds.
8. Repeat and expand the garden.

The experience should feel rewarding from the very first interaction.

## 4. Garden

Start with a 3×3 garden grid containing nine plots.

Each plot can have one of the following states:

- Empty soil.
- Newly planted seed.
- Sprout.
- Growing plant.
- Mature plant.
- Ready to harvest.

Each growth stage should have a distinct visual representation.

Tapping a plot should perform or present the appropriate action based on its current state.

Keep the garden as the central visual element of the application.

## 5. Initial Plants

Implement five plant types with configurable gameplay values.

| Plant | Seed cost | Growth time | Harvest reward |
|---|---:|---:|---:|
| Carrot | 5 coins | 30 seconds | 10 coins |
| Strawberry | 10 coins | 1 minute | 20 coins |
| Sunflower | 15 coins | 2 minutes | 30 coins |
| Tomato | 20 coins | 3 minutes | 45 coins |
| Pumpkin | 30 coins | 5 minutes | 70 coins |

Start the player with 50 coins.

These values are initial balancing suggestions. Keep them centralized and easy to modify.

Ensure the player cannot become permanently stuck without enough coins to plant another seed. Consider a free basic seed as a recovery mechanism.

## 6. Growth Mechanics

- Watering starts the growth process.
- Plants progress through visual growth stages automatically.
- Growth continues while the application is closed.
- Calculate growth using persisted timestamps rather than background timers.
- Display remaining growth time when appropriate.
- Mature plants remain available until harvested.
- Plants never die from neglect.
- Do not punish players for being away.

Use an injectable time provider to make growth mechanics testable.

## 7. Application Screens

### Garden Screen

The primary gameplay screen should contain:

- Coin balance.
- Garden grid.
- Selected seed or gardening tool.
- Seed selection button.
- Visual growth indicators.
- Settings access.
- Friendly contextual instructions.

### Seed Shop

Display available plants with:

- Plant illustration.
- Seed price.
- Growth duration.
- Harvest reward.
- Purchase and selection actions.

Clearly communicate when the player cannot afford a seed.

### Collection Screen

Display all available plant types and basic statistics:

- Plants discovered.
- Total plants harvested.
- Harvest count per plant.
- Undiscovered plants, if applicable.

### Settings Screen

Include:

- System default, light, and dark themes.
- Sound effects toggle, if sound is implemented.
- Haptic feedback toggle.
- About dialog.
- Application version.
- Reset garden with confirmation.

Use simple navigation. Avoid adding screens that do not meaningfully improve the game.

## 8. Visual Design

Create a cozy, modern, polished visual identity.

Design direction:

- Soft pastel colors.
- Warm earthy tones.
- Rounded garden plots.
- Charming plant illustrations.
- Gentle shadows and subtle depth.
- Generous spacing.
- Friendly typography.
- Minimal interface clutter.
- Smooth, playful animations.

Suggested color palette:

- Leaf green: #65A30D
- Forest green: #3F6212
- Cream: #FFF8E7
- Soil brown: #A16207
- Sky blue: #BAE6FD
- Soft pink: #F9A8D4
- Sunshine yellow: #FDE047

The game should feel like a miniature illustrated garden rather than a generic Material 3 productivity application.

Use Compose Canvas, vector drawables, or original local graphical assets for plants and garden elements.

Do not use emojis as the primary production artwork.

## 9. Animations and Feedback

Add lightweight, satisfying animations:

- Seed planting animation.
- Water droplets when watering.
- Gentle plant growth transitions.
- Subtle plant movement.
- Harvest celebration.
- Floating coin reward.
- Coin balance animation.
- Button press feedback.

Use optional haptic feedback for meaningful interactions.

Animations must not block gameplay or significantly affect performance.

## 10. Persistence

Persist the following locally:

- Coin balance.
- Garden plot states.
- Planted seed types.
- Planting and watering timestamps.
- Harvest statistics.
- User preferences.

Ensure that:

- Closing the application does not lose progress.
- Process death and configuration changes are handled correctly.
- Harvesting cannot award coins twice.
- Purchasing and planting cannot create a negative balance.
- Related database updates are transactional.

## 11. Architecture

Use a pragmatic package structure similar to:

- data/local
- data/repository
- domain/model
- domain/repository
- domain/usecase
- presentation/garden
- presentation/shop
- presentation/collection
- presentation/settings
- presentation/components
- presentation/navigation
- ui/theme
- di

Separate game logic from Compose UI.

Keep plant definitions and game balancing configuration centralized.

Avoid unnecessary abstraction, excessive use cases, and premature modularization.

## 12. Testing

Implement meaningful unit tests covering:

- Plant growth calculations.
- Growth stage transitions.
- Seed affordability.
- Coin deductions.
- Harvest rewards.
- Duplicate harvest prevention.
- Offline growth progression.
- Invalid plot actions.
- Game reset.

Add basic Compose UI tests for the primary gameplay loop where practical.

Run the available build, lint, and test commands before declaring implementation complete.

## 13. Accessibility and Quality

- Support different Android screen sizes.
- Handle edge-to-edge layouts correctly.
- Provide accessible content descriptions.
- Use appropriate touch target sizes.
- Maintain readable color contrast.
- Support light and dark themes.
- Keep gameplay responsive.
- Avoid unnecessary permissions.
- Store user-facing strings in string resources.

## 14. MVP Scope

Do not implement the following in the initial version:

- Multiplayer.
- Online accounts.
- Cloud synchronization.
- Advertisements.
- In-app purchases.
- Daily streak penalties.
- Complex weather systems.
- Plant diseases.
- Energy limitations.
- Complicated crafting systems.
- Push notifications.

These may be considered in future releases.

## 15. Implementation Workflow

Before making changes:

1. Inspect the current working directory.
2. Check Git status and recent commits if a repository exists.
3. Inspect the existing project structure, Gradle configuration, dependencies, and conventions.
4. Read any AGENTS.md or other project-specific instructions.
5. Determine whether to initialize a new project or extend an existing one.
6. Present a concise implementation plan.
7. Ask for clarification only when a decision materially affects the product or architecture.

Implement the game incrementally:

**Phase 1:** Project foundation, architecture, theme, and navigation.

**Phase 2:** Garden grid, plant models, and core game mechanics.

**Phase 3:** Persistence, offline growth, and coin economy.

**Phase 4:** Seed shop, collection, and settings.

**Phase 5:** Artwork, animations, accessibility, and visual polish.

**Phase 6:** Testing, bug fixes, and documentation.

Build and validate the application after each major phase.

Do not overwrite unrelated existing changes, commit, push, or publish the application without explicit approval.

## 16. Definition of Done

The MVP is complete when:

- The application builds successfully.
- A new player can immediately start gardening.
- The complete plant, water, grow, harvest, and purchase loop works.
- All five plant types are functional.
- Game progress survives application restarts.
- Offline growth works correctly.
- The interface looks polished and cohesive.
- Core game logic tests pass.
- No backend or internet connection is required.
- A README documents architecture, gameplay, build instructions, and future roadmap.

At the end of the session, provide:

- Implementation summary.
- Important architectural decisions.
- Files created or modified.
- Build and test results.
- Known limitations.
- Recommended next steps.

Prioritize a small, delightful, finished game over a large collection of unfinished features.

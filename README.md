## Kotlin Social App – Project Overview

This project is a simple social-media style Android app built with **Kotlin**, using:

- **Local SQLite database via Room** for users and posts
- **MVVM** architecture (ViewModels + repositories)
- **Material design UI** (auth card, feed, create-post card)
- **Gallery and camera image input** for posts

Below is a high-level explanation of the important parts of the codebase.

---

## 1. Architecture & Data Flow

### Layers

- **UI layer (Activities / Fragments)**
  - `AuthActivity` + `LoginFragment` / `RegisterFragment`
  - `FeedActivity` + side drawer
  - `CreatePostActivity`
  - `EditProfileActivity`
- **ViewModels**
  - `AuthViewModel`
  - `FeedViewModel`
  - `CreatePostViewModel`
- **Data / Repository layer**
  - `AuthRepository`
  - `PostRepository`
  - `SessionManager`
  - Room database (`AppDatabase`, `UserDao`, `PostDao`, `UserEntity`, `PostEntity`)

### Basic flow

1. User opens app → `AuthActivity` (launcher).
2. User logs in or registers → `AuthViewModel` → `AuthRepository` → Room (`UserDao`).
3. On success → navigate to `FeedActivity`.
4. `FeedActivity` uses `FeedViewModel` + `PostRepository` to observe posts from Room as a `Flow` / LiveData and displays them in a `RecyclerView` via `PostAdapter`.
5. User clicks **Add Post** (FAB or drawer) → `CreatePostActivity`.
6. User picks an image (gallery or camera) + writes caption → `CreatePostViewModel` → `PostRepository` to insert a `PostEntity` into Room.
7. Feed automatically updates because it is observing the posts table.

---

## 2. Room Database (SQLite)

**Files:**

- `data/local/Entities.kt`
  - `UserEntity` – table `users`
    - Fields: `id`, `email`, `username`, `passwordHash`, `createdAt`
  - `PostEntity` – table `posts`
    - Fields: `id`, `userId`, `username`, `imageUri`, `caption`, `createdAt`
- `data/local/Daos.kt`
  - `UserDao`
    - `insertUser(user: UserEntity): Long`
    - `getUserByEmail(email: String): UserEntity?`
    - `getUserById(id: Long): UserEntity?`
  - `PostDao`
    - `insertPost(post: PostEntity): Long`
    - `observePosts(): Flow<List<PostEntity>>` (ordered by newest first)
- `data/local/AppDatabase.kt`
  - `@Database(entities = [UserEntity::class, PostEntity::class], version = 1)`
  - Exposes `userDao()` and `postDao()`
  - `getInstance(context)` is a singleton builder using `Room.databaseBuilder`.

Room gives you typed access to tables and handles SQLite creation/queries for you.

---

## 3. Session & Repositories

### `SessionManager`

**File:** `data/SessionManager.kt`

Stores the ID of the currently logged-in user in `SharedPreferences`:

- `saveUserId(userId: Long)`
- `getUserId(): Long?`
- `clear()` – for logout

### `AuthRepository`

**File:** `data/AuthRepository.kt`

Responsible for **register** and **login** logic, using Room + `SessionManager`:

- `register(username, email, password): Result<Unit>`
  - Checks if a user with this email already exists.
  - Creates a new `UserEntity` and inserts it.
  - Saves `userId` in `SessionManager` to keep the user logged in.
- `login(email, password): Result<Unit>`
  - Looks up `UserEntity` by email.
  - Compares the stored `passwordHash` with the typed password (plaintext for demo).
  - On success, saves `userId` in `SessionManager`.
- `logout()` – clears the session.
- `getCurrentUserId()` – reads from `SessionManager`.

### `PostRepository`

**File:** `data/PostRepository.kt`

Handles post operations:

- `observePosts(): Flow<List<PostEntity>>`
  - Returns a stream of posts ordered by `createdAt DESC`.
- `createPost(imageUri: String, caption: String): Result<Unit>`
  - Reads current user ID from `SessionManager`.
  - Gets user data from `UserDao`.
  - Creates a `PostEntity` with `imageUri` (a string path/URI), caption, and timestamp.
  - Inserts it via `PostDao`.

---

## 4. ViewModels (MVVM)

### `AuthViewModel`

**File:** `ui/auth/AuthViewModel.kt`

Wraps `AuthRepository` for the auth UI:

- Exposes:
  - `isLoading: LiveData<Boolean>`
  - `errorMessage: LiveData<String?>`
  - `authSuccess: LiveData<Boolean>`
- Methods:
  - `register(username, email, password)` – validates input, then calls repository.
  - `login(email, password)` – validates input, then calls repository.

The auth fragments observe these LiveData values to show progress, errors, and navigate to the feed on success.

### `FeedViewModel`

**File:** `ui/feed/FeedViewModel.kt`

- Wraps `PostRepository`.
- Exposes `posts: LiveData<List<PostEntity>>` from `observePosts().asLiveData()`.
- `FeedActivity` observes `posts` and submits them into `PostAdapter`.

### `CreatePostViewModel`

**File:** `ui/create/CreatePostViewModel.kt`

Manages state for creating a post:

- `selectedImageUri: LiveData<Uri?>`
- `isPosting: LiveData<Boolean>`
- `errorMessage: LiveData<String?>`
- `postSuccess: LiveData<Boolean>`
- `setImageUri(uri: Uri?)` – set current image.
- `createPost(caption: String)` – validate, then call `PostRepository.createPost`.

---

## 5. UI – Auth (Login / Register)

### `AuthActivity`

**File:** `ui/auth/AuthActivity.kt`

- Hosts `LoginFragment` and `RegisterFragment` in `activity_auth.xml`.
- Uses **ViewBinding** (`ActivityAuthBinding`).
- Observes `authSuccess` on `AuthViewModel` and navigates to `FeedActivity` on success.

### `LoginFragment`

**File:** `ui/auth/LoginFragment.kt`

- Layout: `fragment_login.xml` (Material TextInputLayouts + button):
  - Email field
  - Password field (with toggle visibility)
  - Login button
  - “No account? Register” text
- On login button click → `authViewModel.login(email, password)`.
- On “Register” text click → replace fragment in `fragmentContainer` with `RegisterFragment`.

### `RegisterFragment`

**File:** `ui/auth/RegisterFragment.kt`

- Layout: `fragment_register.xml`:
  - Username, Email, Password fields
  - Register button
  - “Already have an account? Login” link
- On register click → `authViewModel.register(...)`.
- On “Login” link → `popBackStack()` to go back to login.

The auth screen sits in a rounded white card with a gradient background for a more professional look.

---

## 6. UI – Feed & Drawer

### `FeedActivity`

**File:** `ui/feed/FeedActivity.kt`  
Layout: `activity_feed.xml`

Key parts:

- **DrawerLayout + NavigationView**:
  - Side drawer menu items (from `menu/menu_drawer.xml`):
    - `nav_edit_profile` → opens `EditProfileActivity`.
    - `nav_add_post` → opens `CreatePostActivity`.
    - `nav_logout` → clears session and returns to `AuthActivity`.
- **Top App Bar** (`MaterialToolbar`):
  - Title: “Feed”.
  - `ActionBarDrawerToggle` connects the toolbar navigation icon (hamburger) to the drawer.
- **RecyclerView** with `PostAdapter` to show posts.
- **FloatingActionButton** centered at the bottom to add new posts.

On start:

- Checks `SessionManager.getUserId()`. If null, redirect to `AuthActivity`.
- Sets up the drawer toggle and navigation item click listeners.
- Observes posts from `FeedViewModel` to update the list and show/hide the empty-state message.

### `PostAdapter`

**File:** `ui/feed/PostAdapter.kt`  
Layout item: `item_post.xml`

- Extends `ListAdapter<PostEntity, PostViewHolder>` with `DiffUtil`.
- Binds:
  - Username
  - Timestamp (formatted with `SimpleDateFormat`)
  - Image loaded via **Coil** (`imagePost.load(post.imageUri)`).
  - Caption text.

---

## 7. UI – Create Post (Gallery + Camera)

### Layout: `activity_create_post.xml`

- Card with:
  - Title: “Create post”
  - `ImageView imagePreview`
  - Row with:
    - `buttonPickImage` – select from gallery.
    - `buttonOpenCamera` – take a photo.
  - Caption `TextInputLayout` / `TextInputEditText`
  - ProgressBar + “Post” button.

### `CreatePostActivity`

**File:** `ui/create/CreatePostActivity.kt`

Responsibilities:

- Configure two `ActivityResult` launchers:
  - `pickImageLauncher` (`ActivityResultContracts.GetContent`) – choose from gallery.
  - `takePictureLauncher` (`ActivityResultContracts.TakePicture`) – capture photo with camera.
- When “Pick image” is tapped:

  ```kotlin
  pickImageLauncher.launch("image/*")
  ```

- When “Use camera” is tapped:
  - `openCamera()` creates a temporary image file in `cacheDir/images/`.
  - Wraps it in a `content://` URI via `FileProvider`.
  - Launches `takePictureLauncher`.
  - On success, sets `selectedImageUri` in the ViewModel.

- Observes `selectedImageUri` to update `imagePreview`.
- Observes `isPosting` to show/hide `progressBar` and disable the post button.
- On `postSuccess`, shows a toast and finishes the Activity.

### `FileProvider` and paths

- Manifest (`AndroidManifest.xml`) includes:

  ```xml
  <provider
      android:name="androidx.core.content.FileProvider"
      android:authorities="${applicationId}.fileprovider"
      android:exported="false"
      android:grantUriPermissions="true">
      <meta-data
          android:name="android.support.FILE_PROVIDER_PATHS"
          android:resource="@xml/file_paths" />
  </provider>
  ```

- `res/xml/file_paths.xml` defines:

  ```xml
  <paths>
      <cache-path name="images" path="images/" />
  </paths>
  ```

This allows the camera app to write to your app’s cache directory and lets your app read the resulting image safely.

---

## 8. UI – Edit Profile

### `EditProfileActivity`

**File:** `ui/profile/EditProfileActivity.kt`  
Layout: `activity_edit_profile.xml`

- Simple card UI with:
  - Title: “Edit profile”
  - Username and email text fields.
  - Save button (currently just finishes the Activity).

Opened from the drawer’s **Edit profile** item. You can extend it to read/write `UserEntity` via `UserDao`.

---

## 9. Gradle & Dependencies

Key points:

- **Kotlin 2.2.0** and **AGP 8.13.2** (from `gradle/libs.versions.toml`).
- Important libraries:
  - `androidx.activity:activity-ktx` – for `by viewModels()` and Activity APIs.
  - `androidx.fragment:fragment-ktx` – for `commit {}` in fragments.
  - `androidx.lifecycle:*` – ViewModel + LiveData.
  - `androidx.room:*` – Room database.
  - `io.coil-kt:coil` – image loading.
  - Material Components libraries for modern UI widgets.

`app/build.gradle.kts` enables:

- `viewBinding = true`
- `kapt` for Room’s annotation processing

---

## 10. How to Run

1. Open the project in **Android Studio**.
2. Click **Sync Project with Gradle Files**.
3. Build and run on an emulator or device.
4. Flow:
   - Register a new user → redirected to feed.
   - Use **Add Post** button (bottom center) or drawer → create post with gallery or camera.
   - View posts in the feed; they are stored locally in SQLite via Room.
   - Open drawer to edit profile or logout.

This README is meant as a high-level guide; for detailed behavior, open each referenced file in the IDE and follow along with this summary.


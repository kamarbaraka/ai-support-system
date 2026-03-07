## 🏗 Build & Distribution

This project utilizes **[GraalVM Native Image](https://www.graalvm.org/latest/reference-manual/native-image/)** to compile the Java bytecode into **standalone, platform-specific executables**.

This eliminates the need for a pre-installed JVM on the target machine and significantly reduces startup time and memory footprint.

### ✨ Benefits

- 🚀 **Fast startup**
- 🧠 **Low memory footprint**
- 📦 **No JVM dependency on target machines**
- 🌍 **Cross-platform binaries**

---

## 🎥 Native Image Build Demonstration

[![Build Java Native Images with GraalVM](https://img.youtube.com/vi/4zOQ7o7F0tE/maxresdefault.jpg)](https://www.youtube.com/watch?v=4zOQ7o7F0tE)

Click the image above to watch a demonstration of building **Java native executables using GraalVM**.

---

# 📋 1. Prerequisites

Before building, ensure your environment meets the following requirements.

| Requirement | Version | Download |
|-------------|--------|----------|
| Java Development Kit | **GraalVM JDK 21+** | https://www.graalvm.org/downloads/ |
| Build Tool | **Maven 3.9.9+** | https://maven.apache.org/download.cgi |
| Native Image | GraalVM Component | https://www.graalvm.org/latest/reference-manual/native-image/ |

Install Native Image if not already installed:

```bash
gu install native-image
```

---

# 🧰 C++ Toolchain

Native compilation requires a platform-specific compiler.

---

## 🐧 Linux

Install required packages:

Debian / Ubuntu:

```bash
sudo apt install gcc g++ zlib1g-dev
```

RHEL / Fedora / CentOS:

```bash
sudo yum install gcc glibc-devel zlib-devel
```

---

## 🪟 Windows

Install **Visual Studio Build Tools**:

https://visualstudio.microsoft.com/visual-cpp-build-tools/

During installation select:

```
Desktop development with C++
```

This installs the **Microsoft C++ compiler (`cl.exe`)** required by GraalVM.

---

## 🍎 macOS

Install **Xcode Command Line Tools**:

```bash
xcode-select --install
```

---

# ⚙️ 2. Compiling the Native Binary

To generate the native executable for your **current operating system**, run:

```bash
mvn clean package
```

The build will:

1. Compile Java sources
2. Run GraalVM Native Image
3. Produce a platform-specific executable

More about Maven:

https://maven.apache.org/guides/index.html

---

# 📦 3. Build Outputs

After a successful build, the `target/` directory will contain:

```
target/
├── cross-platform-app-windows-x86_64.exe
├── launcher.sh
├── launcher.bat
├── config/
├── README.md
├── LICENSE
└── distribution-package
```

### Generated Artifacts

| Artifact | Description |
|--------|-------------|
| Native Binary | Platform executable (e.g. `cross-platform-app-windows-x86_64.exe`) |
| Distribution Package | `.zip` (Windows) or `.tar.gz` (Linux/macOS) |
| Launcher Scripts | Simplified runtime startup |

Distribution packages include:

- Executable binary
- `launcher.sh` / `launcher.bat`
- `/config` directory
- `README.md`
- `LICENSE`

---

# ▶️ 4. Running the Application

You can run the application using the included **launcher scripts**, which handle environment path configuration automatically.

---

## Linux / macOS

Make the launcher executable:

```bash
chmod +x ./target/launcher.sh
```

Run the application:

```bash
./target/launcher.sh
```

---

## Windows

Run the launcher script:

```powershell
.\target\launcher.bat
```

---

# 🤖 5. CI/CD Pipeline

This project is configured for **cross-platform builds using GitHub Actions**.

GitHub Actions documentation:

https://docs.github.com/en/actions

Upon pushing to the `main` branch, the pipeline triggers a **matrix build** across:

| Platform | Runner |
|--------|--------|
| Linux | `ubuntu-latest` |
| Windows | `windows-latest` |
| macOS | `macos-latest` |

Each runner generates a **native binary and distribution package**, enabling releases for all supported platforms.

Example workflow location:

```
.github/workflows/build.yml
```

---

# 💡 Helpful Hint for Windows Users

When building locally on Windows, you **must run Maven from**:

```
x64 Native Tools Command Prompt for Visual Studio
```

Running the build from **PowerShell or standard CMD** will typically fail because the system cannot locate the **Microsoft C++ compiler (`cl.exe`)** required for native compilation.

The Native Tools Command Prompt automatically configures:

- `PATH`
- `INCLUDE`
- `LIB`

These variables allow **GraalVM Native Image** to find the required compilation tools.

---

# 📚 Additional Resources

GraalVM Native Image documentation:

https://www.graalvm.org/latest/reference-manual/native-image/

GraalVM GitHub repository:

https://github.com/oracle/graal

Apache Maven:

https://maven.apache.org

GitHub Actions:

https://docs.github.com/en/actions
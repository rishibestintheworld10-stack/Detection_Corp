DetectionCorp: AR-Powered Vision and Spatial Analytics
DetectionCorp is a high-performance Android platform built for the Project Save Humans initiative. It integrates real-time AI hazard identification with ARCore spatial mapping to provide 3D environmental awareness.

Core Features
ARCore Spatial Mapping: Utilizes ARCore 1.53 SLAM technology for markerless 3D distance measurement to hazards.

Real-time AI Detection: Employs LiteRT (2026) models for high-speed fire and smoke identification.

Unified Camera Architecture: Grants ARCore exclusive hardware control to prevent GL Context errors and resource contention.

Automated Emergency Alerts: Integrated with Firebase Realtime Database and Gmail API for incident logging.

Signal Processing Strategy
Sporadic Event Handling: The system uses temporal smoothing to manage sporadic visual data, such as intermittent smoke wisps, preventing false-negative triggers.

Non-Sporadic Tracking: For non-sporadic, sustained fires, the system locks persistent ARCore anchors to maintain precise 3D coordinates as the user moves.

Technical Architecture
ARCore Frame Pipeline: Pulls YUV_420_888 images directly from the ARCore Session for inference.

Hardware Acceleration: Optimized for 2026 GPU and NPU delegates using Java 17.

Android SDK 36: Compiled for the latest mobile standards and security protocols.

Installation and Setup
Clone the repository.

Place the google-services.json file in the app folder.

Open in Android Studio and ensure SDK 36 is installed.

Sync Gradle and build.

Usage
Launch the app and grant Camera and Location permissions.

Move the device slowly to allow ARCore to detect surfaces and initialize the 3D map.

Point the camera at a hazard; the AI will detect the object while ARCore calculates the distance.

Incident data is automatically synced to your Firebase console.

Author
Rishi Kumar
Student, Department of AI and Machine Learning

License
Distributed under the Apache 2.0 License

# Graphium Workspace 0.1.0

Requires JDK 21+. Windows: double-click `run.bat`. Linux/macOS: `bash run.sh`. Maven: `mvn package`.

Included: MDI windows, cascade/tile, plot (several functions split by `;`, pan/zoom, PNG export),
solver (Newton, bisection, trapezoidal, Simpson, derivative), calculator, CSV import/export,
project save/open (.gxp) with layout.

Simplified from the design doc: no external libraries (own plot panel, `.gxp` is a properties file, not JSON),
flat package, computation and file I/O run on the UI thread.
Not yet: unit tests, ODE, regression, logging framework, packaging.

Expressions need explicit `*` (2*x). Trig uses radians.

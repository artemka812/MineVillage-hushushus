// swift-tools-version: 5.9
import PackageDescription
let package = Package(name: "MineVillage", platforms: [.iOS(.v17)], products: [.library(name: "MineVillageCore", targets: ["MineVillageCore"]), .executable(name: "MineVillageDemo", targets: ["MineVillageDemo"])], targets: [.target(name: "MineVillageCore"), .executableTarget(name: "MineVillageDemo", dependencies: ["MineVillageCore"]), .testTarget(name: "MineVillageCoreTests", dependencies: ["MineVillageCore"])])

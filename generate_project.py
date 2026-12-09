"""Generate the small Xcode project without third-party tools."""
from pathlib import Path
import hashlib

root = Path(__file__).resolve().parent
project = root / 'MineVillage.xcodeproj'
project.mkdir(exist_ok=True)
objects = []
def uid(name):
    return hashlib.sha256(name.encode()).hexdigest()[:24].upper()
def add(name, text):
    objects.append(f'{uid(name)} = {{ {text} }};')
    return uid(name)

files = ['MineVillage/MineVillageApp.swift', 'MineVillage/Persistence.swift']
refs = []
builds = []
for file in files:
    refs.append(add(file, f'isa = PBXFileReference; lastKnownFileType = sourcecode.swift; path = "{file}"; sourceTree = "<group>";'))
    builds.append(add('build'+file, f'isa = PBXBuildFile; fileRef = {uid(file)};'))
app = add('app', 'isa = PBXFileReference; explicitFileType = wrapper.application; path = MineVillage.app; sourceTree = BUILT_PRODUCTS_DIR;')
add('products', f'isa = PBXGroup; children = ({app},); name = Products; sourceTree = "<group>";')
add('group', f'isa = PBXGroup; children = ({",".join(refs)},{uid("products")},); sourceTree = "<group>";')
add('sources', f'isa = PBXSourcesBuildPhase; buildActionMask = 2147483647; files = ({",".join(builds)},); runOnlyForDeploymentPostprocessing = 0;')
add('package', 'isa = XCLocalSwiftPackageReference; relativePath = .;')
add('core', f'isa = XCSwiftPackageProductDependency; package = {uid("package")}; productName = MineVillageCore;')
add('corebuild', f'isa = PBXBuildFile; productRef = {uid("core")};')
add('frameworks', f'isa = PBXFrameworksBuildPhase; buildActionMask = 2147483647; files = ({uid("corebuild")},); runOnlyForDeploymentPostprocessing = 0;')
add('target', f'isa = PBXNativeTarget; buildConfigurationList = {uid("targetconfigs")}; buildPhases = ({uid("sources")},{uid("frameworks")},); buildRules = (); dependencies = (); name = MineVillage; packageProductDependencies = ({uid("core")},); productName = MineVillage; productReference = {app}; productType = "com.apple.product-type.application";')
for mode in ['Debug','Release']:
    add('project'+mode, f'isa = XCBuildConfiguration; buildSettings = {{ SDKROOT = iphoneos; IPHONEOS_DEPLOYMENT_TARGET = 17.0; SWIFT_VERSION = 5.0; CLANG_ENABLE_MODULES = YES; }}; name = {mode};')
    add('target'+mode, f'isa = XCBuildConfiguration; buildSettings = {{ PRODUCT_NAME = "$(TARGET_NAME)"; PRODUCT_BUNDLE_IDENTIFIER = com.minevillage.app; GENERATE_INFOPLIST_FILE = YES; INFOPLIST_KEY_UILaunchScreen_Generation = YES; INFOPLIST_KEY_UISupportedInterfaceOrientations = UIInterfaceOrientationPortrait; TARGETED_DEVICE_FAMILY = 1; CURRENT_PROJECT_VERSION = 1; MARKETING_VERSION = 1.0; CODE_SIGN_STYLE = Automatic; SWIFT_OPTIMIZATION_LEVEL = "{ "-Onone" if mode == "Debug" else "-O" }"; }}; name = {mode};')
for scope in ['project','target']:
    add(scope+'configs', f'isa = XCConfigurationList; buildConfigurations = ({uid(scope+"Debug")},{uid(scope+"Release")},); defaultConfigurationIsVisible = 0; defaultConfigurationName = Release;')
add('project', f'isa = PBXProject; attributes = {{ LastUpgradeCheck = 1600; }}; buildConfigurationList = {uid("projectconfigs")}; compatibilityVersion = "Xcode 14.0"; developmentRegion = ru; knownRegions = (ru,en,Base,); mainGroup = {uid("group")}; packageReferences = ({uid("package")},); productRefGroup = {uid("products")}; projectDirPath = ""; projectRoot = ""; targets = ({uid("target")},);')
(project / 'project.pbxproj').write_text('// !$*UTF8*$!\n{ archiveVersion = 1; classes = {}; objectVersion = 56; objects = {\n'+'\n'.join(objects)+f'\n}}; rootObject = {uid("project")}; }}\n',encoding='utf-8')
print(project)
schemes = project / 'xcshareddata' / 'xcschemes'
schemes.mkdir(parents=True, exist_ok=True)
(schemes / 'MineVillage.xcscheme').write_text(f'''<?xml version="1.0" encoding="UTF-8"?>
<Scheme LastUpgradeVersion="1600" version="1.3">
  <BuildAction parallelizeBuildables="YES" buildImplicitDependencies="YES"><BuildActionEntries><BuildActionEntry buildForTesting="YES" buildForRunning="YES" buildForProfiling="YES" buildForArchiving="YES" buildForAnalyzing="YES"><BuildableReference BuildableIdentifier="primary" BlueprintIdentifier="{uid('target')}" BuildableName="MineVillage.app" BlueprintName="MineVillage" ReferencedContainer="container:MineVillage.xcodeproj"/></BuildActionEntry></BuildActionEntries></BuildAction>
  <LaunchAction buildConfiguration="Debug" selectedDebuggerIdentifier="Xcode.DebuggerFoundation.Debugger.LLDB" selectedLauncherIdentifier="Xcode.IDEFoundation.Launcher.LLDB" launchStyle="0" useCustomWorkingDirectory="NO" ignoresPersistentStateOnLaunch="NO" debugDocumentVersioning="YES" debugServiceExtension="internal" allowLocationSimulation="YES"><BuildableProductRunnable runnableDebuggingMode="0"><BuildableReference BuildableIdentifier="primary" BlueprintIdentifier="{uid('target')}" BuildableName="MineVillage.app" BlueprintName="MineVillage" ReferencedContainer="container:MineVillage.xcodeproj"/></BuildableProductRunnable></LaunchAction>
  <ProfileAction buildConfiguration="Release" shouldUseLaunchSchemeArgsEnv="YES" savedToolIdentifier="" useCustomWorkingDirectory="NO" debugDocumentVersioning="YES"/>
  <AnalyzeAction buildConfiguration="Debug"/>
  <ArchiveAction buildConfiguration="Release" revealArchiveInOrganizer="YES"/>
</Scheme>
''', encoding='utf-8')

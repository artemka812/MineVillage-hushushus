import Foundation
import MineVillageCore

// A small playable Windows demonstration of the same rules as the iOS app.
let saveURL = URL(fileURLWithPath: FileManager.default.currentDirectoryPath).appendingPathComponent(".local-game.json")
var game = Village()
do {
    if FileManager.default.fileExists(atPath:saveURL.path) {
        game = try JSONDecoder().decode(Village.self,from:Data(contentsOf:saveURL))
    }
} catch {
    print("Сохранение не удалось загрузить: \(error). Файл оставлен без изменений.")
    exit(1)
}
func status() {
    print("\nMineVillage — день \(game.day), уровень \(game.level)")
    print(game.resources.description)
    print("Жители: \(game.villagers.count)/\(game.capacity), защита: \(game.defense)")
    for (index,b) in game.buildings.enumerated() { print("Здание \(index+1): \(b.type.title)") }
    for p in game.villagers { print("Житель \(p.number): \(game.profession(of:p).title)") }
    if game.pendingEvent != nil { print("Торговец ждёт ответа: buy или decline") }
}
let help = """
Команды:
 status | next | invite | upgrade | logs | quit
 build house/farm/sawmill/quarry/tower
 assign НОМЕР_ЖИТЕЛЯ НОМЕР_ЗДАНИЯ (0 — снять профессию)
 trade wood/stone/food/buyFood
 buy | decline — ответ торговцу
 reset — начать новую игру после подтверждения
"""
print(help)
status()
while true {
    print("> ",terminator: "")
    guard let input = readLine() else { break }
    let args = input.split(separator:" ").map(String.init)
    guard let command = args.first else { continue }
    if command == "quit" { break }
    if command == "status" { status(); continue }
    if command == "help" { print(help); continue }
    if command == "logs" { for log in game.logs { print("День \(log.day): \(log.summary)") }; continue }
    var next = game
    do {
        switch command {
        case "next": print(try next.nextDay(event:GameConfig.randomEvent()))
        case "invite": try next.invite()
        case "upgrade": try next.upgrade()
        case "build": guard args.count == 2, let type = BuildingType(rawValue:args[1]) else { throw GameError("Укажите тип здания") }; try next.build(type)
        case "trade": guard args.count == 2, let trade = Trade(rawValue:args[1]) else { throw GameError("Укажите сделку") }; try next.trade(trade)
        case "assign":
            guard args.count == 3, let number = Int(args[1]), let slot = Int(args[2]), slot >= 0, slot <= next.buildings.count, let person = next.villagers.first(where: { $0.number == number }) else { throw GameError("Проверьте номера жителя и здания") }
            try next.assign(person.id,buildingID:slot == 0 ? nil : next.buildings[slot-1].id)
        case "buy": try next.resolveTrader(buy:true)
        case "decline": try next.resolveTrader(buy:false)
        case "reset": print("Удалить прогресс? Введите YES:"); guard readLine() == "YES" else { continue }; next = Village()
        default: print(help); continue
        }
        try JSONEncoder().encode(next).write(to:saveURL,options:.atomic)
        game = next
        status()
    } catch { print("Действие не выполнено: \(error.localizedDescription)") }
}

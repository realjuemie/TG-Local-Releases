import Foundation
import Security
import TDLibFramework

typealias JSON = [String: Any]
extension Dictionary where Key == String, Value == Any {
    func obj(_ key: String) -> JSON { self[key] as? JSON ?? [:] }
    func str(_ key: String) -> String { self[key] as? String ?? "" }
    func num(_ key: String) -> Int { (self[key] as? NSNumber)?.intValue ?? Int(str(key)) ?? 0 }
    var type: String { str("@type") }
}
struct Problem: LocalizedError {
    let message: String
    init(_ text: String) { message = text }
    var errorDescription: String? { message }
}

enum Vault {
    static var query: JSON {
        [kSecClass as String:kSecClassGenericPassword, kSecAttrService as String:"TGLocal.setup",
         kSecAttrAccount as String:"telegram"]
    }
    static func read() -> JSON {
        var q = query
        q[kSecReturnData as String] = true
        var result: CFTypeRef?
        guard SecItemCopyMatching(q as CFDictionary, &result) == errSecSuccess,
              let data = result as? Data else { return [:] }
        return (try? JSONSerialization.jsonObject(with:data) as? JSON) ?? [:]
    }
    static func save(_ config: JSON) throws {
        let attrs: JSON = [kSecValueData as String:try JSONSerialization.data(withJSONObject:config),
                           kSecAttrAccessible as String:kSecAttrAccessibleWhenUnlockedThisDeviceOnly]
        var status = SecItemUpdate(query as CFDictionary, attrs as CFDictionary)
        if status == errSecItemNotFound {
            status = SecItemAdd(query.merging(attrs){_,b in b} as CFDictionary,nil)
        }
        if status != errSecSuccess { throw Problem("无法写入系统钥匙串") }
    }
}

@MainActor final class Telegram {
    private var client: Int32 = 0
    private var pending: [String:CheckedContinuation<JSON,Error>] = [:]
    var update: (JSON) -> Void = { _ in }
    func start() {
        guard client == 0 else { return }
        _ = td_execute(#"{"@type":"setLogVerbosityLevel","new_verbosity_level":0}"#)
        client = td_create_client_id()
        DispatchQueue.global(qos:.utility).async { [weak self] in
            while self != nil {
                guard let pointer = td_receive(1) else { continue }
                let bytes = Data(String(cString:pointer).utf8)
                guard let event = try? JSONSerialization.jsonObject(with:bytes) as? JSON else { continue }
                DispatchQueue.main.async { self?.receive(event) }
            }
        }
        td_send(client, #"{"@type":"getAuthorizationState"}"#)
    }
    private func receive(_ event: JSON) {
        if let waiter = pending.removeValue(forKey:event.str("@extra")) {
            if event.type == "error" { waiter.resume(throwing:Problem(event.str("message"))) }
            else { waiter.resume(returning:event) }
        } else if event.type.hasPrefix("update") { update(event) }
    }
    @discardableResult func call(_ type: String, _ args: JSON = [:], timeout: Double = 30) async throws -> JSON {
        try Task.checkCancellation()
        var request = args
        let key = UUID().uuidString
        request["@extra"] = key
        request["@type"] = type
        let text = String(decoding:try JSONSerialization.data(withJSONObject:request),as:UTF8.self)
        return try await withCheckedThrowingContinuation { waiter in
            pending[key] = waiter
            td_send(client,text)
            DispatchQueue.main.asyncAfter(deadline:.now()+timeout) { [weak self] in
                self?.pending.removeValue(forKey:key)?.resume(throwing:Problem("请求超时，请检查网络后重试"))
            }
        }
    }
}

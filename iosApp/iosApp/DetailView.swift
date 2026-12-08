import SwiftUI

/// The pushed destination. On Android the arguments are fields of a
/// `@Serializable` route class; here they are plain `String`s in a
/// `navigationDestination`, and either way the compiler checks the call site.
struct DetailView: View {
    let owner: String
    let name: String

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("\(owner)/\(name)")
                .font(.title2.bold())

            Text("This screen received `owner` and `name` as a typed navigation value, not a string key.")
                .font(.body)

            Spacer()
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(24)
        .navigationTitle(name)
        .navigationBarTitleDisplayMode(.inline)
    }
}

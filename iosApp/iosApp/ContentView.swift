import UIKit
import SwiftUI
import Shared

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Self.Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Self.Context) {}
}

struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
    }
}

// MARK: - Q07 · Pantalla nativa SwiftUI: "Cómo funciona" (se embebe en Compose con UIKitViewController)

private struct Step: Identifiable {
    let id: Int
    let icon: String
    let title: String
    let detail: String
}

struct HowItWorksView: View {
    private let steps = [
        Step(id: 1, icon: "square.and.pencil", title: "Reporta lo que perdiste",
             detail: "Cuéntanos qué es, cómo es y dónde lo viste por última vez. Puedes agregar una foto parecida."),
        Step(id: 2, icon: "magnifyingglass", title: "Buscamos coincidencias",
             detail: "Cada objeto que registra Objetos Perdidos se compara con tu reporte. Te avisamos en Alertas."),
        Step(id: 3, icon: "checkmark.shield", title: "Demuestra que es tuyo",
             detail: "Responde las preguntas de control: algo que solo el dueño sabría. Tus respuestas son privadas."),
        Step(id: 4, icon: "hand.raised", title: "Recógelo en la oficina",
             detail: "Cuando el staff apruebe tu reclamo, te avisamos la fecha. Lleva tu carnet universitario.")
    ]

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                ForEach(steps) { step in
                    HStack(alignment: .top, spacing: 14) {
                        ZStack {
                            Circle().fill(Color.accentColor.opacity(0.15)).frame(width: 44, height: 44)
                            Image(systemName: step.icon).foregroundColor(.accentColor)
                        }
                        VStack(alignment: .leading, spacing: 4) {
                            Text("\(step.id). \(step.title)").font(.headline)
                            Text(step.detail).font(.subheadline).foregroundColor(.secondary)
                        }
                    }
                    .padding(14)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(RoundedRectangle(cornerRadius: 14).fill(Color(.secondarySystemBackground)))
                }
                Text("Pantalla nativa de iOS (SwiftUI)").font(.footnote).foregroundColor(.secondary).padding(.top, 8)
            }
            .padding(16)
        }
    }
}

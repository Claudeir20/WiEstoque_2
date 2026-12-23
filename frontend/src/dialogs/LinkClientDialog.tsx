import { useEffect, useRef, useState, type FormEvent } from "react"
import { api } from "../api"

export default function LinkClientDialog({
  router,
  close,
  saved,
}: {
  router: { id: string; name: string; technician: string; clientCode: string }
  close: () => void
  saved: () => Promise<void>
}) {
  const dialog = useRef<HTMLDialogElement>(null)
  const pending = useRef(false)
  const [clientCode, setClientCode] = useState(router.clientCode)
  const [saving, setSaving] = useState(false)
  const [done, setDone] = useState(false)
  const [error, setError] = useState("")
  useEffect(() => {
    const element = dialog.current
    element?.showModal()
    return () => element?.close()
  }, [])
  async function submit(event: FormEvent) {
    event.preventDefault()
    if (pending.current || done) return
    pending.current = true
    setSaving(true)
    setError("")
    try {
      await api(
        `/routers/${router.id}/client`,
        { clientCode: clientCode.trim() },
        "PUT",
      )
      setDone(true)
      try {
        await saved()
        close()
      } catch {
        setError(
          "Cliente vinculado. Feche e use Atualizar dados para atualizar a tela.",
        )
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : "Não foi possível salvar.")
    } finally {
      pending.current = false
      setSaving(false)
    }
  }
  return (
    <dialog
      ref={dialog}
      className="card removal-dialog edit-product-dialog"
      aria-labelledby="link-client-title"
      onCancel={(event) => {
        event.preventDefault()
        if (!pending.current) close()
      }}
    >
      <h2 id="link-client-title">
        {router.clientCode ? "Alterar cliente" : "Vincular cliente"}
      </h2>
      <p>
        <span className="removal-name">{router.name}</span>, retirado por{" "}
        {router.technician}. O código fica registrado na saída deste roteador.
        Deixe vazio para remover o vínculo.
      </p>
      <form onSubmit={(event) => void submit(event)}>
        <fieldset disabled={saving || done}>
          <label>
            Código do cliente
            <input
              autoFocus
              value={clientCode}
              maxLength={255}
              onChange={(e) => setClientCode(e.target.value)}
            />
          </label>
        </fieldset>
        {error && (
          <p className="removal-error" role="alert">
            {error}
          </p>
        )}
        <div className="registration-actions">
          <button
            type="button"
            className="secondary-button"
            disabled={saving}
            onClick={close}
          >
            {done ? "Fechar" : "Cancelar"}
          </button>
          {!done && (
            <button className="primary-button" disabled={saving}>
              {saving ? "Salvando…" : "Salvar"}
            </button>
          )}
        </div>
      </form>
    </dialog>
  )
}

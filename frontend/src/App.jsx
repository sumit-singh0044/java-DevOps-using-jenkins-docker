import { useState } from 'react'

const API_URL = '/api/users' // goes through the API gateway (see vite.config.js / nginx.conf)

function errorMessage(status) {
  if (status === 400) return 'Please enter a valid name and email.'
  if (status === 409) return 'This email is already registered.'
  if (status >= 500) return 'The server is not available right now. Please try again.'
  return `Something went wrong (HTTP ${status}).`
}

export default function App() {
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [status, setStatus] = useState('idle') // idle | loading | success | error
  const [message, setMessage] = useState('')
  const [savedUser, setSavedUser] = useState(null)

  async function handleSubmit(e) {
    e.preventDefault()
    setStatus('loading')
    setMessage('')

    try {
      const res = await fetch(API_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ name: name.trim(), email: email.trim() }),
      })

      if (res.ok) {
        const user = await res.json()
        setSavedUser(user)
        setStatus('success')
        setName('')
        setEmail('')
      } else {
        setMessage(errorMessage(res.status))
        setStatus('error')
      }
    } catch {
      setMessage('Cannot reach the server. Is the API gateway running?')
      setStatus('error')
    }
  }

  function reset() {
    setStatus('idle')
    setSavedUser(null)
    setMessage('')
  }

  return (
    <main className="card">
      <h1>User Registration</h1>

      {status === 'success' ? (
        <div className="success">
          <div className="tick">&#10003;</div>
          <h2>User saved</h2>
          <p>
            {savedUser?.name} ({savedUser?.email})
            <br />
            ID: {savedUser?.id}
          </p>
          <button onClick={reset}>Add another user</button>
        </div>
      ) : (
        <form onSubmit={handleSubmit}>
          <label>
            Name
            <input
              type="text"
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="Your name"
              required
              disabled={status === 'loading'}
            />
          </label>

          <label>
            Email
            <input
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="you@example.com"
              required
              disabled={status === 'loading'}
            />
          </label>

          {status === 'error' && <p className="error">{message}</p>}

          <button type="submit" disabled={status === 'loading'}>
            {status === 'loading' ? 'Saving...' : 'Register'}
          </button>
        </form>
      )}
    </main>
  )
}

'use client'

import { createContext, useContext, useState, ReactNode } from 'react'
import { cn } from '@/lib/utils'

interface TabsContextType<T extends string = string> {
  value: T
  onValueChange: (value: T) => void
}

const TabsContext = createContext<TabsContextType | null>(null)

function useTabsContext<T extends string = string>() {
  const context = useContext(TabsContext) as TabsContextType<T> | null
  if (!context) {
    throw new Error('Tabs components must be used within Tabs')
  }
  return context
}

interface TabsProps<T extends string = string> {
  value: T
  onValueChange: (value: T) => void
  children: ReactNode
  className?: string
}

export function Tabs({ value, onValueChange, children, className }: TabsProps) {
  return (
    <TabsContext.Provider value={{ value, onValueChange }}>
      <div className={cn('w-full', className)}>{children}</div>
    </TabsContext.Provider>
  )
}

interface TabsListProps {
  children: ReactNode
  className?: string
}

export function TabsList({ children, className }: TabsListProps) {
  return (
    <div
      className={cn(
        'inline-flex h-10 items-center justify-center rounded-md bg-gray-100 dark:bg-gray-800 p-1 text-gray-500 dark:text-gray-400',
        className
      )}
    >
      {children}
    </div>
  )
}

interface TabsTriggerProps<T extends string = string> {
  value: T
  children: ReactNode
  className?: string
  disabled?: boolean
}

export function TabsTrigger<T extends string = string>({ value, children, className, disabled }: TabsTriggerProps<T>) {
  const { value: currentValue, onValueChange } = useTabsContext<T>()
  const isActive = currentValue === value

  return (
    <button
      type="button"
      onClick={() => !disabled && onValueChange(value)}
      disabled={disabled}
      className={cn(
        'inline-flex items-center justify-center whitespace-nowrap rounded-sm px-3 py-1.5 text-sm font-medium transition-all focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-maddy-500 focus-visible:ring-offset-2 disabled:pointer-events-none disabled:opacity-50',
        isActive
          ? 'bg-white dark:bg-gray-700 text-gray-900 dark:text-white shadow-sm'
          : 'hover:text-gray-900 dark:hover:text-white',
        className
      )}
    >
      {children}
    </button>
  )
}

interface TabsContentProps<T extends string = string> {
  value: T
  children: ReactNode
  className?: string
}

export function TabsContent<T extends string = string>({ value, children, className }: TabsContentProps<T>) {
  const { value: currentValue } = useTabsContext<T>()

  if (currentValue !== value) {
    return null
  }

  return (
    <div
      className={cn(
        'mt-2 ring-offset-background focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2',
        className
      )}
    >
      {children}
    </div>
  )
}